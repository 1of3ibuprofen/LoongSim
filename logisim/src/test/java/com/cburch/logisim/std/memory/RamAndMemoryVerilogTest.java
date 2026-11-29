package com.cburch.logisim.std.memory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.cburch.logisim.circuit.Circuit;
import com.cburch.logisim.circuit.CircuitState;
import com.cburch.logisim.comp.Component;
import com.cburch.logisim.data.Value;
import com.cburch.logisim.file.Loader;
import com.cburch.logisim.file.LogisimFile;
import com.cburch.logisim.fpga.designrulecheck.Netlist;
import com.cburch.logisim.fpga.designrulecheck.NetlistComponent;
import com.cburch.logisim.fpga.gui.FPGAReport;
import com.cburch.logisim.instance.Instance;
import com.cburch.logisim.instance.InstanceState;
import com.cburch.logisim.instance.StdAttr;
import com.cburch.logisim.proj.Project;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.junit.Test;

public class RamAndMemoryVerilogTest {
  @Test
  public void closeHexFrameHandlesNullAndLoggerHandlesUnpropagatedState() throws Exception {
    Ram.closeHexFrame(null);
    LogisimFile file = new Loader(null).openLogisimFile(new ByteArrayInputStream(
        ("<project source=\"3.3.6\" version=\"1.0\">"
            + "<lib desc=\"#Memory\" name=\"0\"/><main name=\"main\"/>"
            + "<circuit name=\"main\"><comp lib=\"0\" name=\"RAM\" loc=\"(200,200)\"/></circuit>"
            + "</project>").getBytes(StandardCharsets.UTF_8)));
    Circuit circuit = file.getMainCircuit();
    Component comp = circuit.getNonWires().iterator().next();
    Instance instance = Instance.getInstanceFor(comp);
    Project project = new Project(file);
    try {
      CircuitState circState = new CircuitState(project, circuit);
      InstanceState instState = circState.getInstanceState(instance);
      assertEquals(Value.NIL, new Ram.Logger().getLogValue(instState, 0L));
      Ram ram = (Ram) comp.getFactory();
      MemState attached = ram.getState(instance, circState);
      assertNotNull(attached);
      assertNotNull(instance.getData(circState));
    } finally {
      project.getSimulator().shutDown();
    }
  }

  @Test
  public void unconnectedClockDoesNotEmitConstantEdgeInVerilog() throws Exception {
    LogisimFile file = new Loader(null).openLogisimFile(new ByteArrayInputStream(
        ("<project source=\"3.3.6\" version=\"1.0\">"
            + "<lib desc=\"#Memory\" name=\"0\"/><main name=\"main\"/>"
            + "<circuit name=\"main\">"
            + "<comp lib=\"0\" name=\"RAM\" loc=\"(200,200)\">"
            + "<a name=\"label\" val=\"R1\"/>"
            + "</comp>"
            + "<comp lib=\"0\" name=\"SimpleCounter\" loc=\"(500,200)\"/>"
            + "</circuit></project>").getBytes(StandardCharsets.UTF_8)));
    Circuit circuit = file.getMainCircuit();
    FPGAReport report = new FPGAReport(message -> {});
    circuit.ClearAnnotationLevel();
    circuit.Annotate(false, report, false);
    Netlist nets = circuit.getNetList();
    nets.clear();
    nets.DesignRuleCheckResult(report, "Verilog", true, new ArrayList<>());
    RamVerilogGenerator ramGen = new RamVerilogGenerator();
    SimpleCounterVerilogGenerator counterGen = new SimpleCounterVerilogGenerator();
    boolean sawRam = false;
    boolean sawCounter = false;
    for (NetlistComponent netComp : nets.GetNormalComponents()) {
      Component comp = netComp.GetComponent();
      if (comp.getFactory() instanceof Ram) {
        sawRam = true;
        String code = String.join("\n",
            ramGen.GetInlinedCode(nets, 1L, netComp, report, "main", "Verilog"));
        assertFalse(code.contains("posedge 1'b0"));
        assertFalse(code.contains("negedge 1'b0"));
        assertFalse(code.contains("always @("));
      } else if (comp.getFactory() instanceof SimpleCounter) {
        sawCounter = true;
        String code = String.join("\n",
            counterGen.GetInlinedCode(nets, 2L, netComp, report, "main", "Verilog"));
        assertFalse(code.contains("posedge 1'b0"));
        assertFalse(code.contains("negedge 1'b0"));
        assertFalse(code.contains("always @("));
      }
    }
    assertTrue(sawRam);
    assertTrue(sawCounter);
  }

  @Test
  public void fallingEdgeRamWithGlobalClockUsesNegedge() throws Exception {
    LogisimFile file = new Loader(null).openLogisimFile(new ByteArrayInputStream(
        ("<project source=\"3.3.6\" version=\"1.0\">"
            + "<lib desc=\"#Wiring\" name=\"0\"/><lib desc=\"#Memory\" name=\"1\"/>"
            + "<main name=\"main\"/><circuit name=\"main\">"
            + "<comp lib=\"0\" name=\"Clock\" loc=\"(100,270)\"/>"
            + "<comp lib=\"1\" name=\"RAM\" loc=\"(200,200)\">"
            + "<a name=\"trigger\" val=\"falling\"/>"
            + "</comp>"
            + "<wire from=\"(100,270)\" to=\"(200,270)\"/>"
            + "</circuit></project>").getBytes(StandardCharsets.UTF_8)));
    Circuit circuit = file.getMainCircuit();
    Netlist nets = circuit.getNetList();
    FPGAReport report = new FPGAReport(message -> {});
    nets.DesignRuleCheckResult(report, "Verilog", true, new ArrayList<>());
    RamVerilogGenerator ramGen = new RamVerilogGenerator();
    for (NetlistComponent netComp : nets.GetNormalComponents()) {
      if (netComp.GetComponent().getFactory() instanceof Ram) {
        MemoryVerilogGenerator.Clock clock = ramGen.clock(
            nets, netComp,
            RamAppearance.getClkIndex(0, netComp.GetComponent().getAttributeSet()),
            netComp.GetComponent().getAttributeSet().getValue(StdAttr.TRIGGER) == StdAttr.TRIG_RISING);
        assertTrue(clock.connected);
        if (nets.RequiresGlobalClockConnection()) {
          assertTrue("Expected negedge for falling-edge RAM on global clock, got: " + clock.edge,
              clock.edge.startsWith("negedge "));
        }
      }
    }
  }
}
