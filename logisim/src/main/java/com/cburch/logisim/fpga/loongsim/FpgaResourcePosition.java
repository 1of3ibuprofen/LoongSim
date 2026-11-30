package com.cburch.logisim.fpga.loongsim;

import com.cburch.logisim.fpga.loongsim.LoongSimBoardCatalog.Area;

/** Physical positions in the upright board photo, independent of legacy HDL bus ordering. */
public final class FpgaResourcePosition {
  private final Area area;
  private final String label, description, brief;
  private final int column, row, columns, rows;
  private final double x, y, width, height;

  private FpgaResourcePosition(Area area, String label, String description, String brief,
      int column, int row, int columns, int rows) {
    this(area, label, description, brief, column, row, columns, rows,
        area.getX() + column * area.getWidth() / (double) columns,
        area.getY() + row * area.getHeight() / (double) rows,
        area.getWidth() / (double) columns,
        area.getHeight() / (double) rows);
  }

  private FpgaResourcePosition(Area area, String label, String description, String brief,
      int column, int row, int columns, int rows,
      double x, double y, double width, double height) {
    this.area = area;
    this.label = label;
    this.description = description;
    this.brief = brief;
    this.column = column;
    this.row = row;
    this.columns = columns;
    this.rows = rows;
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
  }

  public Area getArea() { return area; }
  public String getLabel() { return label; }
  public String getDescription() { return description; }
  public String getBrief() { return brief; }
  public int getColumn() { return column; }
  public int getRow() { return row; }
  public int getColumns() { return columns; }
  public int getRows() { return rows; }
  public double getX() { return x; }
  public double getY() { return y; }
  public double getWidth() { return width; }
  public double getHeight() { return height; }

  public static FpgaResourcePosition forResource(String id) {
    return forResource(id, FpgaTargetPlatform.LOONGSON_BOX);
  }

  public static FpgaResourcePosition forResource(String id, FpgaTargetPlatform platform) {
    if (id == null) return null;
    if (platform != null && platform.isRemote()) {
      return forRemoteResource(id);
    }
    if (id.matches("switch\\[[0-7]\\]")) {
      int index = 7 - bit(id);
      return horizontal(Area.SWITCH, "SW" + index, "拨码开关这一排", index, 8);
    }
    if (id.matches("led\\[(?:[0-9]|1[0-5])\\]")) {
      int index = 15 - bit(id);
      return horizontal(Area.LED, "LED" + (index + 1), "单色 LED 这一排", index, 16);
    }
    if (LoongSimBoardCatalog.isDisplay(id)) {
      int index = LoongSimBoardCatalog.displayPosition(id);
      return horizontal(Area.DISPLAY, "数码管 " + index, "数码管这一排", index, 8);
    }
    if (id.matches("btn_step\\[[01]\\]")) {
      int index = bit(id), row = 1 - index;
      String side = index == 0 ? "下方" : "上方";
      return new FpgaResourcePosition(Area.STEP, "按钮 " + index,
          "拨码开关右侧，两个按钮中" + side + "的一个", "两个按钮中" + side + "的一个", 0, row, 1, 2);
    }
    if (id.equals("resetn")) {
      return new FpgaResourcePosition(Area.RESET, "复位键", "拨码开关左侧的独立按钮", "拨码开关左侧", 0, 0, 1, 1);
    }
    if (LoongSimBoardCatalog.isKeypadKey(id)) {
      int key = LoongSimBoardCatalog.keypadIndex(id), row = key / 4, column = key % 4;
      String position = "第" + (row + 1) + "行第" + (column + 1) + "列";
      return new FpgaResourcePosition(Area.KEYPAD, "矩阵按键 " + (key + 1),
          "矩阵键盘从上往下" + position + "（列从左往右数）", position, column, row, 4, 4);
    }
    // Clock has no verified photo coordinate. Color channels are not assigned an unverified left/right position.
    return null;
  }

  private static FpgaResourcePosition forRemoteResource(String id) {
    if (id.matches("dip_sw\\[(?:[0-9]|[12][0-9]|3[01])\\]")) {
      int b = bit(id);
      int index = 31 - b;
      return horizontalRect(Area.SWITCH, "SW" + (b + 1), "拨码开关这一排", index, 32,
          74, 533, 496, 56);
    }
    if (id.matches("leds\\[(?:[0-9]|1[0-5])\\]")) {
      int b = bit(id);
      int index = 15 - b;
      return horizontalRect(Area.LED, "D" + (b + 1), "单色 LED 这一排", index, 16,
          494, 118, 441, 53);
    }
    if (LoongSimBoardCatalog.isDisplay(id)) {
      int pos = LoongSimBoardCatalog.displayPosition(id);
      int index = pos == 1 ? 0 : 1; // dpy1 is left, dpy0 is right
      String label = pos == 0 ? "数码管 0 (dpy0)" : "数码管 1 (dpy1)";
      String brief = pos == 0 ? "右位 · dpy0" : "左位 · dpy1";
      return new FpgaResourcePosition(Area.DISPLAY, label,
          "左上方数码管，" + brief, brief, index, 0, 2, 1,
          246 + index * 200.0 / 2.0, 81, 200.0 / 2.0, 152);
    }
    if (id.equals("reset_btn")) {
      return new FpgaResourcePosition(Area.RESET, "BTN6 (RST)",
          "下方中间偏左的复位按钮 BTN6", "复位按钮 BTN6", 0, 0, 1, 1,
          590, 515, 48, 100);
    }
    if (id.equals("clock_btn")) {
      return new FpgaResourcePosition(Area.RESET, "BTN5 (CLK)",
          "下方中间的时钟按钮 BTN5", "时钟按钮 BTN5", 0, 0, 1, 1,
          652, 515, 50, 100);
    }
    if (id.matches("touch_btn\\[[0-3]\\]")) {
      int b = bit(id);
      int index = 3 - b;
      return horizontalRect(Area.STEP, "BTN" + (b + 1), "右侧通用按钮这一排", index, 4,
          712, 556, 224, 58);
    }
    return null;
  }

  private static FpgaResourcePosition horizontal(Area area, String label, String group, int index, int count) {
    String position = "左起第" + (index + 1) + "个" + (index == 0 ? "（最左）" : index == count - 1 ? "（最右）" : "");
    return new FpgaResourcePosition(area, label, group + "，" + position, position, index, 0, count, 1);
  }

  private static FpgaResourcePosition horizontalRect(Area area, String label, String group,
      int index, int count, double rx, double ry, double rw, double rh) {
    String position = "左起第" + (index + 1) + "个" + (index == 0 ? "（最左）" : index == count - 1 ? "（最右）" : "");
    double cellW = rw / count;
    return new FpgaResourcePosition(area, label, group + "，" + position, position,
        index, 0, count, 1, rx + index * cellW, ry, cellW, rh);
  }

  private static int bit(String id) { return Integer.parseInt(id.substring(id.indexOf('[') + 1, id.indexOf(']'))); }
}
