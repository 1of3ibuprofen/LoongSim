# LoongSim 开发、架构与打包指南

本文档整合了 LoongSim 的代码结构、源码构建、FPGA 后端架构、Windows / Loongnix 打包流程、软件内更新机制以及自动化测试验证方案。

## 目录

- [1. 仓库目录结构](#1-仓库目录结构)
- [2. 源码运行与 Gradle 构建](#2-源码运行与-gradle-构建)
- [3. FPGA 后端架构与工程输出规范](#3-fpga-后端架构与工程输出规范)
- [4. Windows 私有工具链与安装包构建](#4-windows-私有工具链与安装包构建)
- [5. 内置检查更新与 Release 发布规范](#5-内置检查更新与-release-发布规范)
- [6. 自动化测试与 FPGA 回归验证](#6-自动化测试与-fpga-回归验证)
- [7. 附录：历史 Loongnix 构建参考](#7-附录历史-loongnix-构建参考)

---

## 1. 仓库目录结构

```text
LoongSim/
├── docs/                       文档中心（使用手册、完整更新日志、开发指南）
├── fpga/
│   ├── boards/loongson-a7/     龙芯 A7 (xc7a200tfbg676-1) XDC 模板与引脚核对记录
│   ├── boards/remote-fpga/     远程 FPGA 平台 XDC 模板与板卡正面实景图
│   └── runtime/windows-x64/    Windows 私有 FPGA 工具链（由脚本安装，不提交 Git）
├── logisim/                    Java 主程序（JDK 11 编译）与 Gradle 工程
├── toolchain/                  Windows 工具安装、驱动准备、精简与 WiX 打包脚本
├── local/                      本地工作区与测试/示例产物（Git 忽略）
└── dist/                       打包输出目录（MSI/EXE/DEB 与校验清单，Git 忽略）
```

---

## 2. 源码运行与 Gradle 构建

Java 源码使用 **JDK 11** 字节码目标，运行时需 JDK 11 或更高版本；打包 Windows 应用镜像和安装包需 **JDK 17**（`jpackage`）与 **WiX 3.14**。

```powershell
# 从源码直接启动 LoongSim
.\logisim\gradlew.bat -p logisim --no-daemon run

# 运行单元测试并生成 fat JAR (logisim/build/libs/)
.\logisim\gradlew.bat -p logisim --no-daemon test shadowJar
```

macOS / Linux 可在 `logisim/` 下执行 `./gradlew run` 或 `./gradlew test shadowJar`。

---

## 3. FPGA 后端架构与工程输出规范

### 3.1 双平台目标与板卡适配
`FpgaTargetPlatform` 定义了两个目标硬件平台：
- **`LOONGSON_BOX`（龙芯 FPGA 实验箱）**：XC7A200T / FBG676 / -1，100 MHz（`clk`），8 位共阴动态扫描数码管，4×4 矩阵键盘。物理低电平有效的 `led[*]`、`resetn`、`btn_step[*]` 均由 `FpgaBoardAdapter` / `FpgaDisplayMapping` 自动生成反相适配逻辑，使电路内部统一保持高电平有效。
- **`REMOTE_PLATFORM`（远程 FPGA 实验平台）**：XC7A200T / FBG676，50 MHz（`clk_50M`），32 位拨码开关（`dip_sw[31..0]`）、16 颗高电平单色 LED（`leds[15..0]`）、`reset_btn`/`clock_btn`/`touch_btn[3..0]`、2 位直驱数码管。资源映射列表在 `LoongSimBoardCatalog.mappingResources(REMOTE_PLATFORM)` 中按高位到低位降序排列，与面板从左到右布局一致。

### 3.2 导出与实现流程
流程顺序：**生成电路 Verilog → 端口映射确认 → 生成本电路 XDC → Yosys 综合 → nextpnr-xilinx 布局布线 → fasm2frames / xc7frames2bit 生成 `.bit`**。

工程目录核心文件清单：
- `verilog/`：导出电路 HDL、`loongsim-board-interface.v`（板级电平与数码管适配）、`loongsim-clock-support.v`（`*_LoongSimTop` 时钟树封装）。
- `top-module.txt` 与 `sources.list`：严格指定综合顶层与源文件列表，Yosys 阶段会校验顶层必须在清单中。
- `port-labels.json` 与 `mapping.json`：保存电路中文标签与“电路端口 → 板卡资源”映射关系（支持总线逐位拆分）。
- `constraints.xdc` 与 `implementation.xdc`：后者移除 Vivado 专用的 `CLOCK_DEDICATED_ROUTE BACKBONE` 属性以适配 openXC7。
- `<电路名>.bit`（以及 `design.fasm`、`design.frames`、`routed.json`、`timing.json`）与 `logs/`：各阶段输出与日志；重新导出或修改映射后会清理旧位流，防止误下载旧产物。

---

## 4. Windows 私有工具链与安装包构建

### 4.1 工具链组成与版本锁定
Windows 运行时不依赖 WSL、Vivado 或系统 Python，锁定版本记录在 `toolchain/windows-tools.lock.json`：
- **Yosys / ABC / Python 3.11 / openFPGALoader**：来自 OSS CAD Suite `2026-10-21`（含项目补丁以支持 Xilinx 03fd:0007/0008 与 Digilent FTDI）。
- **nextpnr-xilinx / Project X-Ray / xc7a200tfbg676-1 数据库**：来自 openXC7 工具包 `2026-10-27`。

### 4.2 构建与打包命令

```powershell
# 1. 下载、校验并解压私有工具目录（不改动系统 PATH 或 USB 驱动）
.\toolchain\install-windows-tools.ps1

# 2. 编译下载器兼容助手（需 w64devkit + CMake）
.\toolchain\build-windows-xpcu.ps1

# 3. 构建 JAR 并生成精简的 Windows 应用镜像（copy-windows-a7-runtime.ps1 自动剔除冗余器件与文件）
.\logisim\gradlew.bat -p logisim --no-daemon test shadowJar
.\toolchain\package-windows-fpga.ps1 -Java17Home 'JDK17路径'

# 4. 生成 Windows EXE 安装向导与 MSI（需 WiX 3.14）
.\toolchain\package-windows-fpga-installer.ps1 `
  -BranchLabel 'remote-fpga' `
  -InstallerRevision 6 `
  -FtdiDriverDirectory 'local/handoff/drivers/ftdi' `
  -OutputDirectory 'dist/LoongSim-1.2.0-remote-fpga-20261201'
```

关键参数说明：
- `-BranchLabel`：用于区分不同分支的安装包命名（如 `master` / `remote-fpga`）。
- `-InstallerRevision`：同版本号刷新安装包时递增（`0`～`65535`），生成第 4 段内部版本号并启用 MSI 同版本替换。
- `-AppImagePath`：若已有生成好的应用目录，可直接复用以跳过复制工具链；但更新了 JAR 时不要传入此参数。
- `-FtdiDriverDirectory`：传入本地缓存的原版签名 FTDI 驱动目录，可避免在线下载触发 Cloudflare 拦截。
- 如需同时内置 Xilinx 下载器驱动与固件，可额外传入 `-XilinxDriverDirectory` 与 `-XilinxFirmwareDirectory`。

---

## 5. 内置检查更新与 Release 发布规范

入口：**帮助 → 检查更新**（仅手动点击时联网）。

1. 客户端通过 HTTPS 匿名读取 `xuan-xuan7/LoongSim` 的 GitHub Releases（最多最近 100 个），忽略草稿、预发布与历史 `-logisim-only` 标签，按三段版本号排序。
2. Windows x64 匹配对应命名规则的 `.exe` 安装包，读取 GitHub 资产 `sha256:` digest 或同名 `.sha256` 文件进行校验。
3. 校验通过后提示保存电路、退出软件并自动启动安装器。
4. **发布规范**：正式版本需同步更新 `Main.LOONGSIM_VERSION_NAME`、`logisim/loongsim_version.xml` 与 `logisim/gradle.properties`；上传安装包时必须附带 `.sha256` 校验文件。

---

## 6. 自动化测试与 FPGA 回归验证

### 6.1 常规单元测试
普通 `.\logisim\gradlew.bat -p logisim test` 默认跳过原生 FPGA 工具集成测试，但会完整覆盖：
- 组件参考逻辑向量、中文文件名/UTF-8 编码、更新器本地模拟 HTTP 流测试。
- 端口标签、A7 低电平输入/LED 适配、远程平台面板排序、`Memory/RAM/SimpleCounter` Verilog 生成及工作台状态校验。

### 6.2 完整原生 FPGA 回归测试
需要 JDK 11、开发工具目录及 A7 原生运行时：

```powershell
# 完整模式（包含 Yosys/nextpnr/bitstream 真实生成，遇到跳过也会报错）
.\toolchain\test-windows-fpga.ps1

# 验证精简后的应用内运行时
.\toolchain\test-windows-fpga.ps1 `
  -RuntimeDirectory 'dist/LoongSim-1.2.0-remote-fpga-20261201/LoongSim/app/fpga/runtime/windows-x64' `
  -SimulationToolsDirectory 'fpga/runtime/windows-x64/oss-cad-suite' `
  -ResultsDirectory 'local/fpga-regression-new'

# 仅运行纯单元测试（跳过原生工具）
.\toolchain\test-windows-fpga.ps1 -UnitOnly
```

测试脚本会归档 JUnit XML、HTML 报告、测试 `.circ`、导出 Verilog、XDC、工具日志与生成位流，但不连接 JTAG 向实验箱下载（实物上板行为需单独实机验证）。

---

## 7. 附录：历史 Loongnix 构建参考

- Loongnix 20 (LoongArch64) `.deb` 安装包采用离线自包含打包策略：内置裁剪后的 Java 11 JRE、LoongSim JAR、原生编译的 Yosys / nextpnr-xilinx / prjxray / openFPGALoader 以及 `udev` 规则，并通过 `Depends` 复用系统自带的 `python3` 与基础动态库，从而在保持开箱即用的同时将包体积控制在约 120 MB。
- 历史旧世界 Loongnix 构建基线（GCC 7.5+、CMake 3.13.5+、Python 3.7.3 等）记录已随仓库演进归档，当前生产环境统一使用 Java 11 核心与上述构建流程。

---

[返回文档中心](README.md) · [查看详细使用手册](user-manual.md)
