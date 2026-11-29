package com.cburch.logisim.gui.main;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.cburch.logisim.file.Loader;
import com.cburch.logisim.file.LogisimFile;
import com.cburch.logisim.fpga.loongsim.LoongSimFpgaFlow;
import com.cburch.logisim.proj.Project;
import com.cburch.logisim.proj.ProjectEvent;
import com.cburch.logisim.proj.ProjectListener;
import com.cburch.logisim.util.LocaleManager;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FpgaWorkbenchTest {
  @Rule public TemporaryFolder temporary = new TemporaryFolder();

  @Test
  public void exportAutoAnnotationDoesNotMarkDesignChanged() throws Exception {
    LocaleManager.setLocale(Locale.ENGLISH);
    // Unlabeled Pin + unlabeled LED forces Circuit.Annotate() to call proj.doAction(...)
    String xml = String.join("\n",
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
        "<project source=\"3.3.6\" version=\"1.0\">",
        "  <lib desc=\"#Wiring\" name=\"0\"/>",
        "  <lib desc=\"#I/O\" name=\"1\"/>",
        "  <main name=\"main\"/>",
        "  <circuit name=\"main\">",
        "    <comp lib=\"0\" loc=\"(120,120)\" name=\"Pin\"/>",
        "    <comp lib=\"1\" loc=\"(240,120)\" name=\"LED\"/>",
        "    <wire from=\"(120,120)\" to=\"(240,120)\"/>",
        "  </circuit>",
        "</project>");
    LogisimFile file = new Loader(null).openLogisimFile(
        new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    Project project = new Project(file);
    file.getCircuits().forEach(c -> c.SetProject(project));
    try {
      AtomicReference<Thread> exportThread = new AtomicReference<>();
      AtomicBoolean annotationEventSeen = new AtomicBoolean();
      AtomicBoolean invalidated = new AtomicBoolean();
      ProjectListener listener = event -> {
        if (event.getAction() == ProjectEvent.ACTION_START) {
          annotationEventSeen.set(true);
          if (Thread.currentThread() != exportThread.get()) {
            invalidated.set(true);
          }
        }
      };
      project.addProjectListener(listener);
      Path outDir = temporary.newFolder("unlabeled-export").toPath();

      // Run export on a worker thread just like FpgaWorkbench.configurePorts() does
      AtomicReference<Throwable> workerError = new AtomicReference<>();
      Thread worker = new Thread(() -> {
        exportThread.set(Thread.currentThread());
        try {
          new LoongSimFpgaFlow().generateVerilog(project, file.getMainCircuit(), outDir, null);
        } catch (Throwable t) {
          workerError.set(t);
        } finally {
          exportThread.set(null);
        }
      });
      worker.start();
      worker.join();
      if (workerError.get() != null) throw new AssertionError(workerError.get());

      assertTrue("Expected Circuit.Annotate() to emit ACTION_START for unlabeled components",
          annotationEventSeen.get());
      assertFalse("Export's own Annotate() must not invalidate design", invalidated.get());

      // Verify FpgaWorkbench itself declares exportThread guard
      Field guardField = FpgaWorkbench.class.getDeclaredField("exportThread");
      assertTrue(Thread.class.equals(guardField.getType()));
    } finally {
      project.getSimulator().shutDown();
    }
  }
}
