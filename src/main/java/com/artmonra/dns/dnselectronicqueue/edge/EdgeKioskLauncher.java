package com.artmonra.dns.dnselectronicqueue.edge;

import com.artmonra.dns.dnselectronicqueue.ui.UiDialog;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class EdgeKioskLauncher {
    private final Path userDataDir;
    private Process edgeProcess;

    public EdgeKioskLauncher(Path userDataDir) {
        this.userDataDir = userDataDir;
    }

    public void start(String url, Screen target) throws IOException {
        String edgePath = findEdge();
        if (edgePath == null || edgePath.isBlank()) {
            UiDialog.showFatalErrorAndExit(null,"Edge не обнаружен", "В системе не обнаружен Microsoft Edge по стандартным путям. Необходимо уведомить разработчика (Telegram): @ArtMonRa .", null);
            return;
        }

        //Rectangle2D b = target.getBounds();
        //double sx = target.getOutputScaleX();
        //double sy = target.getOutputScaleY();

        Rectangle2D b = target.getBounds();

        int x = (int) Math.round(b.getMinX());
        int y = (int) Math.round(b.getMinY());
        int w = (int) Math.round(b.getWidth());
        int h = (int) Math.round(b.getHeight());

        /*
        int x = (int) Math.round(b.getMinX());
        int y = (int) Math.round(b.getMinY());
        int w = (int) Math.round(b.getWidth());
        int h = (int) Math.round(b.getHeight());
         */

        List<String> cmd = List.of(
                edgePath,

                "--window-position=" + x + "," + y,
                "--window-size=" + w + "," + h,
                "--high-dpi-support=1",
                "--force-device-scale-factor=1",

                "--kiosk", url,
                "--edge-kiosk-type=fullscreen",

                "--no-first-run",
                "--no-default-browser-check",
                "--disable-features=Translate,TranslateUI",
                "--lang=ru",
                "--user-data-dir=" + userDataDir.toAbsolutePath(),
                "--disable-session-crashed-bubble",
                "--overscroll-history-navigation=0"
        );

        System.out.println("EDGE CMD: " + String.join(" ", cmd));

        edgeProcess = new ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .start();

        try {
            Thread.sleep(600);
            if (!edgeProcess.isAlive()) {
                String out = new String(edgeProcess.getInputStream().readAllBytes());
                System.err.println("Edge exited early. Output:\n" + out);
            }
        } catch (InterruptedException ex) {
            UiDialog.showFatalErrorAndExit(null, "Ошибка запуска Edge", "Браузер Edge был запущен с ошибкой. Просьба зафиксировать ошибку и отправить разработчику (Telegram): @ArtMonRa .", ex);
        }
    }

    public void stop() {
        try {
            if (edgeProcess == null) return;

            long pid = edgeProcess.pid();

            if (edgeProcess.isAlive()) {
                edgeProcess.destroy();
            }

            boolean exited = false;
            try {
                exited = edgeProcess.waitFor(4000, TimeUnit.MILLISECONDS);
            } catch (InterruptedException ignored) { }

            if (!exited && isAlive(pid)) {
                killTreeByPid(pid);
            }
        } catch (IOException ignored) {
        }
    }

    public boolean isRunning() {
        return edgeProcess != null && edgeProcess.isAlive();
    }

    private static void killTreeByPid(long pid) throws IOException {
        new ProcessBuilder("cmd", "/c", "taskkill /PID " + pid + " /T /F >nul 2>nul").start();
    }

    private static boolean isAlive(long pid) {
        return ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false);
    }

    private String findEdge() {
        String defaultPath = "\\Microsoft\\Edge\\Application\\msedge.exe";
        String[] candidates = {
                System.getenv("ProgramFiles") + defaultPath,
                System.getenv("ProgramFiles(x86)") + defaultPath
        };
        for (String p : candidates) {
            if (Files.exists(Path.of(p))) return p;
        }
        return null;
    }

    private static int px(double dip, double scale) {
        return (int) Math.round(dip * scale);
    }
}
