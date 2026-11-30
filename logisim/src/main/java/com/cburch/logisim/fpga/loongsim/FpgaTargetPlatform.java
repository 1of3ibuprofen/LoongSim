package com.cburch.logisim.fpga.loongsim;

/** Supported FPGA target platforms for the LoongSim FPGA workflow. */
public enum FpgaTargetPlatform {
  LOONGSON_BOX("龙芯FPGA实验箱", "龙芯 A7", LoongSimBoardCatalog.DEVICE_LABEL,
      LoongSimBoardCatalog.BOARD_ID, "fpga/boards/loongson-a7/loongson-a7-fbg676-1.xdc",
      100_000_000L, "clk", 8, true,
      "/resources/loongsim/board-front.png", LoongSimBoardCatalog.IMAGE_RESOURCE,
      LoongSimBoardCatalog.IMAGE_WIDTH, LoongSimBoardCatalog.IMAGE_HEIGHT),
  REMOTE_PLATFORM("远程FPGA实验平台", "远程 FPGA 平台", LoongSimBoardCatalog.DEVICE_LABEL,
      "remote-fpga-fbg676", "fpga/boards/remote-fpga/remote-fpga-fbg676.xdc",
      50_000_000L, "clk_50M", 2, true,
      "/resources/loongsim/remote-board-front.png", "fpga/boards/remote-fpga/board-front.png",
      1024, 683);

  private final String displayName;
  private final String boardTitle;
  private final String deviceLabel;
  private final String boardId;
  private final String xdcRelativePath;
  private final long clockHz;
  private final String clockResourceId;
  private final int displayCount;
  private final boolean hasBoardImage;
  private final String boardImageClasspath;
  private final String boardImageRelativePath;
  private final int boardImageWidth;
  private final int boardImageHeight;

  FpgaTargetPlatform(String displayName, String boardTitle, String deviceLabel, String boardId,
      String xdcRelativePath, long clockHz, String clockResourceId, int displayCount,
      boolean hasBoardImage, String boardImageClasspath, String boardImageRelativePath,
      int boardImageWidth, int boardImageHeight) {
    this.displayName = displayName;
    this.boardTitle = boardTitle;
    this.deviceLabel = deviceLabel;
    this.boardId = boardId;
    this.xdcRelativePath = xdcRelativePath;
    this.clockHz = clockHz;
    this.clockResourceId = clockResourceId;
    this.displayCount = displayCount;
    this.hasBoardImage = hasBoardImage;
    this.boardImageClasspath = boardImageClasspath;
    this.boardImageRelativePath = boardImageRelativePath;
    this.boardImageWidth = boardImageWidth;
    this.boardImageHeight = boardImageHeight;
  }

  public String displayName() {
    return displayName;
  }

  public String boardTitle() {
    return boardTitle;
  }

  public String deviceLabel() {
    return deviceLabel;
  }

  public String boardId() {
    return boardId;
  }

  public String xdcRelativePath() {
    return xdcRelativePath;
  }

  public long clockHz() {
    return clockHz;
  }

  public int clockMHz() {
    return (int) (clockHz / 1_000_000L);
  }

  public String clockResourceId() {
    return clockResourceId;
  }

  public int displayCount() {
    return displayCount;
  }

  public boolean hasBoardImage() {
    return hasBoardImage;
  }

  public String boardImageClasspath() {
    return boardImageClasspath;
  }

  public String boardImageRelativePath() {
    return boardImageRelativePath;
  }

  public int boardImageWidth() {
    return boardImageWidth;
  }

  public int boardImageHeight() {
    return boardImageHeight;
  }

  public boolean isRemote() {
    return this == REMOTE_PLATFORM;
  }

  @Override
  public String toString() {
    return displayName;
  }
}
