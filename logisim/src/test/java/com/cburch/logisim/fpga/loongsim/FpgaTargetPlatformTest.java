package com.cburch.logisim.fpga.loongsim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FpgaTargetPlatformTest {
  @Rule public TemporaryFolder temporary = new TemporaryFolder();

  @Test public void platformsExposeExpectedPropertiesAndDeviceLabelsWithoutSpeedGrade() {
    assertEquals("龙芯FPGA实验箱", FpgaTargetPlatform.LOONGSON_BOX.displayName());
    assertFalse(FpgaTargetPlatform.LOONGSON_BOX.isRemote());
    assertEquals(100_000_000L, FpgaTargetPlatform.LOONGSON_BOX.clockHz());
    assertEquals(100, FpgaTargetPlatform.LOONGSON_BOX.clockMHz());
    assertEquals("clk", FpgaTargetPlatform.LOONGSON_BOX.clockResourceId());
    assertEquals(8, FpgaTargetPlatform.LOONGSON_BOX.displayCount());
    assertTrue(FpgaTargetPlatform.LOONGSON_BOX.hasBoardImage());

    assertEquals("远程FPGA实验平台", FpgaTargetPlatform.REMOTE_PLATFORM.displayName());
    assertTrue(FpgaTargetPlatform.REMOTE_PLATFORM.isRemote());
    assertEquals(50_000_000L, FpgaTargetPlatform.REMOTE_PLATFORM.clockHz());
    assertEquals(50, FpgaTargetPlatform.REMOTE_PLATFORM.clockMHz());
    assertEquals("clk_50M", FpgaTargetPlatform.REMOTE_PLATFORM.clockResourceId());
    assertEquals(2, FpgaTargetPlatform.REMOTE_PLATFORM.displayCount());
    assertTrue(FpgaTargetPlatform.REMOTE_PLATFORM.hasBoardImage());
    assertTrue(Files.isRegularFile(Path.of("../fpga/boards/remote-fpga/board-front.png")));
    assertTrue(getClass().getResource(FpgaTargetPlatform.REMOTE_PLATFORM.boardImageClasspath()) != null);

    assertFalse(LoongSimBoardCatalog.DEVICE_LABEL.contains("-1"));
    for (FpgaTargetPlatform platform : FpgaTargetPlatform.values()) {
      assertFalse(platform.deviceLabel().contains("-1"));
    }
  }

  @Test public void remoteCatalogContainsExpectedPeripheralsAndActiveHighLeds() {
    List<FpgaResource> resources = LoongSimBoardCatalog.resources(FpgaTargetPlatform.REMOTE_PLATFORM);
    Set<String> ids = resources.stream().map(FpgaResource::getId).collect(Collectors.toSet());
    assertTrue(ids.contains("clk_50M"));
    assertTrue(ids.contains("reset_btn"));
    assertTrue(ids.contains("clock_btn"));
    assertTrue(ids.contains("touch_btn[0]"));
    assertTrue(ids.contains("touch_btn[3]"));
    assertTrue(ids.contains("dip_sw[0]"));
    assertTrue(ids.contains("dip_sw[31]"));
    assertTrue(ids.contains("leds[0]"));
    assertTrue(ids.contains("leds[15]"));
    assertTrue(ids.contains("digit[0].hex"));
    assertTrue(ids.contains("digit[1].a"));
    assertFalse(ids.contains("num_a_g"));
    assertFalse(ids.contains("keypad[0]"));
    assertFalse(ids.contains("led_rg0"));
    assertFalse(ids.contains("digit[2]"));
    assertFalse(LoongSimBoardCatalog.isActiveLowLed("leds[0]"));
    assertTrue(LoongSimBoardCatalog.isActiveLowLed("led[0]"));

    List<FpgaResource> mapping = LoongSimBoardCatalog.mappingResources(FpgaTargetPlatform.REMOTE_PLATFORM);
    Set<String> mappingIds = mapping.stream().map(FpgaResource::getId).collect(Collectors.toSet());
    assertTrue(mappingIds.contains("clk_50M"));
    assertTrue(mappingIds.contains("dip_sw[31]"));
    assertTrue(mappingIds.contains("digit[0].hex"));
    assertFalse(mappingIds.contains("dpy0[0]"));

    Map<String, String> labels = resources.stream()
        .collect(Collectors.toMap(FpgaResource::getId, FpgaResource::getLabel));
    assertEquals("拨码开关 SW1", labels.get("dip_sw[0]"));
    assertEquals("拨码开关 SW32", labels.get("dip_sw[31]"));
    assertEquals("单色 LED D1", labels.get("leds[0]"));
    assertEquals("单色 LED D16", labels.get("leds[15]"));

    FpgaResourcePosition sw32 = FpgaResourcePosition.forResource("dip_sw[31]", FpgaTargetPlatform.REMOTE_PLATFORM);
    FpgaResourcePosition sw1 = FpgaResourcePosition.forResource("dip_sw[0]", FpgaTargetPlatform.REMOTE_PLATFORM);
    assertTrue(sw32.getX() < sw1.getX());
    FpgaResourcePosition d16 = FpgaResourcePosition.forResource("leds[15]", FpgaTargetPlatform.REMOTE_PLATFORM);
    FpgaResourcePosition d1 = FpgaResourcePosition.forResource("leds[0]", FpgaTargetPlatform.REMOTE_PLATFORM);
    assertTrue(d16.getX() < d1.getX());
    FpgaResourcePosition dpy1 = FpgaResourcePosition.forResource("digit[1].hex", FpgaTargetPlatform.REMOTE_PLATFORM);
    FpgaResourcePosition dpy0 = FpgaResourcePosition.forResource("digit[0].hex", FpgaTargetPlatform.REMOTE_PLATFORM);
    assertTrue(dpy1.getX() < dpy0.getX());
    FpgaResourcePosition btn6 = FpgaResourcePosition.forResource("reset_btn", FpgaTargetPlatform.REMOTE_PLATFORM);
    FpgaResourcePosition btn5 = FpgaResourcePosition.forResource("clock_btn", FpgaTargetPlatform.REMOTE_PLATFORM);
    FpgaResourcePosition btn4 = FpgaResourcePosition.forResource("touch_btn[3]", FpgaTargetPlatform.REMOTE_PLATFORM);
    FpgaResourcePosition btn1 = FpgaResourcePosition.forResource("touch_btn[0]", FpgaTargetPlatform.REMOTE_PLATFORM);
    assertTrue(btn6.getX() < btn5.getX() && btn5.getX() < btn4.getX() && btn4.getX() < btn1.getX());
    assertEquals(LoongSimBoardCatalog.Area.RESET, LoongSimBoardCatalog.areaFor("clock_btn"));
    assertEquals(LoongSimBoardCatalog.Area.STEP, LoongSimBoardCatalog.areaFor("touch_btn[0]"));
  }

  @Test public void customBitstreamNameMatchesCircFileAndIsTrackedInArtifacts() throws Exception {
    assertEquals("lab1.bit", FpgaImplementation.bitstreamFileName("lab1.circ"));
    assertEquals("计数器.bit", FpgaImplementation.bitstreamFileName("计数器.circ"));
    assertEquals("design.bit", FpgaImplementation.bitstreamFileName(null));

    Path project = temporary.newFolder().toPath();
    Files.createDirectories(project.resolve("verilog"));
    Files.writeString(project.resolve("top-module.txt"), "top\n", StandardCharsets.UTF_8);
    Files.writeString(project.resolve("sources.list"), "verilog/top.v\n", StandardCharsets.UTF_8);
    Files.writeString(project.resolve("verilog/top.v"),
        "module top(input a, output y); assign y = a; endmodule\n", StandardCharsets.UTF_8);
    Files.writeString(project.resolve("constraints.xdc"),
        "set_property PACKAGE_PIN A1 [get_ports a]\n"
            + "set_property IOSTANDARD LVCMOS33 [get_ports a]\n"
            + "set_property PACKAGE_PIN B1 [get_ports y]\n"
            + "set_property IOSTANDARD LVCMOS33 [get_ports y]\n",
        StandardCharsets.UTF_8);
    Files.writeString(project.resolve("yosys-netlist.json"), "{\"modules\":{}}\n",
        StandardCharsets.UTF_8);
    FpgaBuildArtifacts.recordSynthesis(project);
    Files.write(project.resolve("lab1.bit"), new byte[] {1, 2, 3, 4});
    FpgaBuildArtifacts.recordImplementation(project, "lab1.bit");
    assertEquals(project.resolve("lab1.bit"), FpgaBuildArtifacts.verifiedBitstream(project));
    FpgaBuildArtifacts.clearImplementation(project);
    assertFalse(Files.exists(project.resolve("lab1.bit")));
  }

  @Test public void remoteXdcTemplateGeneratesValidCircuitConstraints() throws Exception {
    Path template = Path.of("../fpga/boards/remote-fpga/remote-fpga-fbg676.xdc");
    assertTrue(Files.isRegularFile(template));
    Path output = temporary.newFolder().toPath().resolve("constraints.xdc");
    Map<String, String> mappings = new LinkedHashMap<>();
    mappings.put("clk_in", "clk_50M");
    mappings.put("sw0", "dip_sw[0]");
    mappings.put("btn0", "touch_btn[0]");
    mappings.put("rst", "reset_btn");
    mappings.put("led0", "leds[0]");
    mappings.put("disp0", "dpy0");
    mappings.put("disp1", "dpy1");

    Set<String> emitted = LoongSimFpgaFlow.generateCircuitXdc(
        template, output, mappings.keySet(), mappings, "remote_top");
    assertEquals(mappings.values().stream().collect(Collectors.toSet()), emitted);
    String xdc = Files.readString(output, StandardCharsets.UTF_8);
    assertTrue(xdc.contains("PACKAGE_PIN K21 [get_ports clk_in]"));
    assertTrue(xdc.contains("PACKAGE_PIN T3 [get_ports {sw0}]"));
    assertTrue(xdc.contains("PACKAGE_PIN B24 [get_ports {led0}]"));
    assertTrue(xdc.contains("PACKAGE_PIN B19 [get_ports {disp0[0]}]"));
    assertTrue(xdc.contains("PACKAGE_PIN G17 [get_ports {disp1[7]}]"));
  }

  @Test public void remoteDisplayMappingEmitsDirectDriveActiveHighPortsAndActiveHighLeds() throws Exception {
    Path project = temporary.newFolder().toPath();
    Files.createDirectories(project.resolve("verilog"));
    FpgaPort hexPort = new FpgaPort("hex_in", FpgaResource.Direction.OUTPUT, 4);
    FpgaPort segPort = new FpgaPort("seg_in", FpgaResource.Direction.OUTPUT, 7);
    FpgaPort ledPort = new FpgaPort("led_out", FpgaResource.Direction.OUTPUT, 1);

    Map<String, String> mappings = new LinkedHashMap<>();
    mappings.put("hex_in", "digit[0].hex");
    mappings.put("seg_in", "digit[1]");
    mappings.put("led_out", "leds[0]");

    FpgaDisplayMapping display = new FpgaDisplayMapping(
        List.of(hexPort, segPort, ledPort),
        List.of(hexPort, segPort, ledPort),
        mappings,
        FpgaTargetPlatform.REMOTE_PLATFORM);
    display.write(project, "remote_top", "remote_circuit", "// header ");

    String verilog = Files.readString(project.resolve("verilog/loongsim-board-interface.v"),
        StandardCharsets.UTF_8);
    assertTrue(verilog.contains("output [7:0] loongsim_display_dpy0;"));
    assertTrue(verilog.contains("output [7:0] loongsim_display_dpy1;"));
    assertTrue(verilog.contains("4'h1: loongsim_decode_hex = 7'h9;"));
    assertTrue(verilog.contains("4'h2: loongsim_decode_hex = 7'h5e;"));
    assertTrue(verilog.contains("4'h3: loongsim_decode_hex = 7'h5b;"));
    assertTrue(verilog.contains("assign loongsim_display_dpy0 = {loongsim_decode_hex("));
    assertTrue(verilog.contains(", 1'b0};"));
    assertTrue(verilog.contains("assign loongsim_display_dpy1 = {{seg_in[0], seg_in[1], seg_in[6], seg_in[5], seg_in[2], seg_in[3], seg_in[4]}, 1'b0};"));
    assertTrue(verilog.contains("assign loongsim_io_0 = led_out;"));
    assertFalse(verilog.contains("~led_out"));
    assertFalse(verilog.contains("loongsim_scan_divider"));
    assertFalse(verilog.contains("num_csn"));
    assertFalse(verilog.contains("loongsim_display_clock"));
  }

  @Test public void activeLowA7InputsAreInvertedAndRemoteMappingMatchesPanelOrder() throws Exception {
    assertTrue(LoongSimBoardCatalog.isActiveLowInput("resetn"));
    assertTrue(LoongSimBoardCatalog.isActiveLowInput("btn_step"));
    assertTrue(LoongSimBoardCatalog.isActiveLowInput("btn_step[0]"));
    assertTrue(LoongSimBoardCatalog.isActiveLowInput("btn_step[1]"));
    assertFalse(LoongSimBoardCatalog.isActiveLowInput("reset_btn"));
    assertFalse(LoongSimBoardCatalog.isActiveLowInput("touch_btn[0]"));
    assertFalse(LoongSimBoardCatalog.isActiveLowInput("switch[0]"));
    assertFalse(LoongSimBoardCatalog.isActiveLowInput("clk"));

    Path a7Project = temporary.newFolder("a7-adapter").toPath();
    Files.createDirectories(a7Project.resolve("verilog"));
    FpgaPort rstPort = new FpgaPort("rst_in", FpgaResource.Direction.INPUT, 1);
    FpgaPort btnPort = new FpgaPort("btns_in", FpgaResource.Direction.INPUT, 2);
    Map<String, String> a7Mappings = new LinkedHashMap<>();
    a7Mappings.put("rst_in", "resetn");
    a7Mappings.put("btns_in[0]", "btn_step[0]");
    a7Mappings.put("btns_in[1]", "switch[0]");
    FpgaBoardAdapter.write(a7Project, "a7_top", "a7_circuit", List.of(rstPort, btnPort), a7Mappings);
    String a7Adapter = Files.readString(a7Project.resolve("verilog/loongsim-board-interface.v"),
        StandardCharsets.UTF_8);
    assertTrue(a7Adapter.contains("assign s_board_value_rst_in = ~rst_in;"));
    assertTrue(a7Adapter.contains("assign s_board_value_btns_in = btns_in ^ 2'h1;"));
    assertTrue(a7Adapter.contains(".rst_in(s_board_value_rst_in)"));
    assertTrue(a7Adapter.contains(".btns_in(s_board_value_btns_in)"));

    Path remoteProject = temporary.newFolder("remote-adapter").toPath();
    Files.createDirectories(remoteProject.resolve("verilog"));
    Map<String, String> remoteMappings = new LinkedHashMap<>();
    remoteMappings.put("rst_in", "reset_btn");
    remoteMappings.put("btns_in[0]", "touch_btn[0]");
    remoteMappings.put("btns_in[1]", "touch_btn[1]");
    FpgaBoardAdapter.write(remoteProject, "remote_top", "remote_circuit", List.of(rstPort, btnPort), remoteMappings);
    String remoteAdapter = Files.readString(remoteProject.resolve("verilog/loongsim-board-interface.v"),
        StandardCharsets.UTF_8);
    assertFalse(remoteAdapter.contains("s_board_value_rst_in"));
    assertFalse(remoteAdapter.contains("s_board_value_btns_in"));

    List<String> mappingIds = LoongSimBoardCatalog.mappingResources(FpgaTargetPlatform.REMOTE_PLATFORM)
        .stream().map(FpgaResource::getId).collect(Collectors.toList());
    assertTrue(mappingIds.indexOf("dip_sw[31]") < mappingIds.indexOf("dip_sw[0]"));
    assertTrue(mappingIds.indexOf("touch_btn[3]") < mappingIds.indexOf("touch_btn[0]"));
    assertTrue(mappingIds.indexOf("leds[15]") < mappingIds.indexOf("leds[0]"));
  }
}
