package com.cburch.logisim.fpga.loongsim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class WindowsNativePathAndProcessTest {
  @Rule public TemporaryFolder temporary = new TemporaryFolder();

  @Test
  public void resolvesRegularFilesInSpaceOrUnicodeDirectories() throws Exception {
    Path asciiDir = temporary.newFolder("ascii").toPath();
    Path asciiFile = Files.writeString(asciiDir.resolve("fw.hex"), "hex");
    if (asciiFile.toString().matches("[\\x20-\\x7e&&[^ ]]+")) {
      assertEquals(asciiFile, WindowsNativePath.resolve(asciiFile));
    }
    Path unicodeDir = Files.createDirectories(temporary.getRoot().toPath().resolve("中文 目录"));
    Path unicodeFile = Files.writeString(unicodeDir.resolve("xusb_xp2.hex"), "hex");
    Path resolvedDir = WindowsNativePath.resolve(unicodeDir);
    Path resolvedFile = WindowsNativePath.resolve(unicodeFile);
    assertTrue(Files.isRegularFile(resolvedFile));
    if (FpgaToolchain.isWindows() && resolvedDir.toString().matches("[\\x20-\\x7e&&[^ ]]+")) {
      assertTrue("Expected Windows 8.3 short path for regular file when parent dir has one: " + resolvedFile,
          resolvedFile.toString().matches("[\\x20-\\x7e&&[^ ]]+"));
    }
  }

  @Test
  public void toolProcessRespondsToInterruptWhileChildIsSilent() throws Exception {
    Path project = temporary.newFolder("tool-interrupt").toPath();
    FpgaToolchain tools = FpgaToolchain.discover();
    List<String> command = FpgaToolchain.isWindows()
        ? List.of("ping", "-n", "6", "127.0.0.1")
        : List.of("sh", "-c", "sleep 5");
    CountDownLatch started = new CountDownLatch(1);
    AtomicReference<Throwable> failure = new AtomicReference<>();
    Thread worker = new Thread(() -> {
      started.countDown();
      try {
        FpgaToolProcess.run(tools, project, command, "interrupt.log", null);
      } catch (Throwable error) {
        failure.set(error);
      }
    });
    worker.start();
    assertTrue(started.await(2, TimeUnit.SECONDS));
    Thread.sleep(300);
    worker.interrupt();
    worker.join(3000);
    assertFalse("Worker thread remained blocked after interrupt", worker.isAlive());
    if (!(failure.get() instanceof InterruptedException)) {
      fail("Expected InterruptedException, got: " + failure.get());
    }
  }
}
