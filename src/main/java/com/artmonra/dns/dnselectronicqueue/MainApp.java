package com.artmonra.dns.dnselectronicqueue;

import com.artmonra.dns.dnselectronicqueue.edge.EdgeKioskLauncher;
import com.artmonra.dns.dnselectronicqueue.io.AppDirectoriesManager;
import com.artmonra.dns.dnselectronicqueue.io.config.ConfigManager;
import com.artmonra.dns.dnselectronicqueue.system.windows.ElevatedCommandExecutor;
import com.artmonra.dns.dnselectronicqueue.system.windows.WindowsAutostart;
import com.artmonra.dns.dnselectronicqueue.system.windows.WindowsEnvironment;
import com.artmonra.dns.dnselectronicqueue.system.windows.WindowsRegistry;
import com.artmonra.dns.dnselectronicqueue.ui.OverlayWindow;
import com.artmonra.dns.dnselectronicqueue.ui.UiDialog;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class MainApp extends Application {

    private EdgeKioskLauncher edge;
    private OverlayWindow overlay;

    private final Properties props = new Properties();

    private double DEFAULT_MARGIN_RIGHT = 10;
    private double DEFAULT_MARGIN_BOTTOM = 10;

    private Screen currentTarget;
    private String currentUrl;
    private Timeline monitorTimeline;
    private boolean switchPromptActive = false;
    private long promptSuppressUntilMs = 0;

    private AppDirectoriesManager appDirectoriesManager;
    private ConfigManager cfgManager;

    private WindowsRegistry registry;
    private ElevatedCommandExecutor executor;
    private WindowsAutostart autostart;

    private void log(String s) {
        try {
            Path dir = (rootDir != null) ? rootDir : getAppDir();
            Path log = dir.resolve("boot.log");
            Files.writeString(log,
                    String.format("[%s] %s%n", new Date(), s),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }

    private void logScreens() {
        Screen primary = Screen.getPrimary();
        Rectangle2D pb = primary.getBounds();
        log("PRIMARY: " + pb);

        for (int i = 0; i < Screen.getScreens().size(); i++) {
            Screen s = Screen.getScreens().get(i);
            Rectangle2D b = s.getBounds();
            Rectangle2D v = s.getVisualBounds();
            log("SCREEN[" + i + "]: " + b + " scale=" + s.getOutputScaleX() + "/" + s.getOutputScaleY());
            log("VISUAL[" + i + "]: " + v + " scale=" + s.getOutputScaleX() + "/" + s.getOutputScaleY());
            System.out.println("Output scale X: " + s.getOutputScaleX());
            System.out.println("Output scale Y: " + s.getOutputScaleY());
        }
    }

    @Override
    public void start(Stage stage) throws IOException {

        // Отключаем завершение работы JavaFX при всех закрытых окнах
        Platform.setImplicitExit(false);

        // а
        appDirectoriesManager = new AppDirectoriesManager();
        cfgManager = new ConfigManager(appDirectoriesManager.getConfigsDir());

        registry = new WindowsRegistry();
        executor = new ElevatedCommandExecutor();
        autostart = new WindowsAutostart(registry, executor);

        createAppDirs();

        // --------- ПЕРЕНОС
        logScreens();

        cfgManager = new ConfigManager(rootDir);
        props.putAll(cfgManager.loadOrEmpty());
        resManager = new ResourceManager(rootDir);

        edge = new EdgeKioskLauncher(edgeProfileDir);

        // check first start
        if (isFirstStart()) {
            props.put(KEY_FIRST, "0");
            cfgManager.save(props);
        }

        String url = props.getProperty(KEY_URL);

        if (url == null || url.isBlank()) url = askUrl();
        if (url == null) {
            Platform.exit();
            return;
        }

        Screen target = chooseSecondaryOrPrimary();
        log("TARGET: " + target.getBounds());

        String exePath = resolveExePath();
        boolean packaged = isPackagedExe();

        boolean needTranslate = !isTranslateDisabled();
        boolean needInPrivate = !isInPrivateDisabled();
        boolean needRun = packaged && !isRunAutostartEnabled(exePath);

        boolean needAdmin = needTranslate || needInPrivate || needRun;

        log("exePath=" + exePath);
        log("packaged=" + packaged);
        log("needTranslate=" + needTranslate + " needInPrivate=" + needInPrivate + " needRun=" + needRun);
        log("needAdmin=" + needAdmin);

        if (needAdmin) {
            try {
                ensureAdminSetup(needTranslate, needInPrivate, needRun, exePath);
            } catch (Exception e) {
                UiDialog.showWarningDialog(null, "Ошибка",
                        "Не удалось применить настройки. Возможно, вы отменили UAC или политики запрещают изменение.",
                        e);
            }
        }

        edge.start(url, target);

        overlay = new OverlayWindow(
                cfgManager,
                resManager,
                props,
                KEY_OVERLAY_IMAGE,
                DEFAULT_MARGIN_RIGHT,
                DEFAULT_MARGIN_BOTTOM
        );
        overlay.build(target, () -> {
            edge.stop();
            Platform.exit();
        }, () ->
            showSwitchCountdownDialog(chooseSecondaryOrPrimary(), 10)
        );
        overlay.show();

        this.currentTarget = target;
        this.currentUrl = url;
        startMonitorGuard();

        stage.hide();

        appDirectoriesManager.
    }

    private void startMonitorGuard() {
        if (monitorTimeline != null) monitorTimeline.stop();

        monitorTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> tickMonitorGuard()));
        monitorTimeline.setCycleCount(Animation.INDEFINITE);
        monitorTimeline.play();
    }

    private void tickMonitorGuard() {
        if (switchPromptActive) return;
        if (System.currentTimeMillis() < promptSuppressUntilMs) return;

        Screen best = chooseSecondaryOrPrimary();
        if (sameScreenBounds(best, currentTarget)) return;

        showSwitchCountdownDialog(best, 10);
    }

    private boolean sameScreenBounds(Screen a, Screen b) {
        if (a == null || b == null) return false;
        Rectangle2D ba = a.getBounds();
        Rectangle2D bb = b.getBounds();
        return ba.getMinX() == bb.getMinX()
                && ba.getMinY() == bb.getMinY()
                && ba.getWidth() == bb.getWidth()
                && ba.getHeight() == bb.getHeight();
    }

    private void showSwitchCountdownDialog(Screen newTarget, int seconds) {
        if (switchPromptActive) return;
        switchPromptActive = true;

        Stage dialog = new Stage(StageStyle.UTILITY);
        dialog.initOwner(overlay.getStage());
        dialog.setAlwaysOnTop(true);
        dialog.setTitle("Смена монитора");

        Label label = new Label();
        Button ok = new Button("Подтвердить");
        Button cancel = new Button("Отмена");

        ok.setDefaultButton(true);
        cancel.setCancelButton(true);

        final int[] left = { seconds };
        label.setText(buildSwitchText(newTarget, left[0]));

        final Timeline[] holder = new Timeline[1];
        holder[0] = new Timeline(new KeyFrame(Duration.seconds(1), ev -> {
            left[0]--;
            label.setText(buildSwitchText(newTarget, left[0]));

            if (left[0] <= 0) {
                holder[0].stop();
                dialog.close();
                switchToTarget(newTarget);
            }
        }));
        holder[0].setCycleCount(seconds);

        ok.setOnAction(ev -> {
            holder[0].stop();
            dialog.close();
            switchToTarget(newTarget);
        });

        cancel.setOnAction(ev -> {
            holder[0].stop();
            dialog.close();
            promptSuppressUntilMs = System.currentTimeMillis() + 30_000;
            switchPromptActive = false;
        });

        HBox btns = new HBox(10, ok, cancel);
        btns.setPadding(new Insets(10));
        VBox root = new VBox(10, label, btns);
        root.setPadding(new Insets(15));

        dialog.setScene(new Scene(root));
        dialog.sizeToScene();
        dialog.centerOnScreen();

        dialog.setOnShown(ev -> holder[0].play());
        dialog.setOnHidden(ev -> {
            holder[0].stop();
            switchPromptActive = false;
        });

        dialog.show();
    }

    private String buildSwitchText(Screen target, int left) {
        Rectangle2D b = target.getBounds();
        return "Обнаружено изменение монитора.\n" +
                "Автоматическое переключение на " + (int)b.getMinX() + ", " + (int)b.getMinY() +
                " (" + b.getWidth() + "x" + b.getHeight() + ")\n" +
                "произойдет через: " + left + " сек.";
    }

    private void switchToTarget(Screen newTarget) {
        try {
            currentTarget = newTarget;

            edge.stop();
            edge.start(currentUrl, currentTarget);

            overlay.relocateTo(currentTarget);
        } catch (IOException ex) {
            UiDialog.showWarningDialog(null, "Ошибка", "Не удалось переключиться на другой монитор.", ex);
        }
    }

    private void createAppDirs() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank())
            appData = System.getProperty("user.home");
        Path dir = Paths.get(appData, APP_DIR);
        edgeProfileDir = dir.resolve(EDGE_PROFILE_NAME);
        try {
            Files.createDirectories(dir);
            Files.createDirectories(edgeProfileDir);
            rootDir = dir;
        } catch (IOException e) {
            throw new RuntimeException("Can't create app folder: ", e);
        }
    }

    private Path getAppDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank())
            appData = System.getProperty("user.home");
        return Paths.get(appData, APP_DIR);
    }

    private void ensureAdminSetup(boolean needTranslate, boolean needInPrivate, boolean needRun, String exePath)
            throws IOException, InterruptedException {

        if (!needTranslate && !needInPrivate && !needRun) return;

        List<String> cmdLines = new ArrayList<>();

        if (needTranslate) {
            cmdLines.add("reg add \"HKLM\\SOFTWARE\\Policies\\Microsoft\\Edge\" /v TranslateEnabled /t REG_DWORD /d 0 /f");
        }
        if (needInPrivate) {
            cmdLines.add("reg add \"HKLM\\SOFTWARE\\Policies\\Microsoft\\Edge\" /v InPrivateModeAvailability /t REG_DWORD /d 1 /f");
        }
        if (needRun) {
            cmdLines.add(buildRunAddCommandHKLM(exePath));
            cmdLines.add("reg delete \"HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\StartupApproved\\Run\" /v \"" + RUN_VALUE_NAME + "\" /f");
            cmdLines.add("reg delete \"HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\StartupApproved\\Run32\" /v \"" + RUN_VALUE_NAME + "\" /f");
        }

        if (needTranslate || needInPrivate) {
            cmdLines.add("taskkill /IM msedge.exe /F");
        }

        runAdminBatch(cmdLines);

        boolean okTranslate = !needTranslate || isTranslateDisabled();
        boolean okInPrivate = !needInPrivate || isInPrivateDisabled();
        boolean okRun = !needRun || isRunAutostartEnabled(exePath);

        if (!okTranslate || !okInPrivate || !okRun) {
            UiDialog.showWarningDialog(null, "Внимание",
                    "Настройка не применилась полностью.\n" +
                            "Возможные причины:\n" +
                            "1) Вы отменили UAC.\n" +
                            "2) Доменные/локальные политики запрещают изменение.",
                    null);
        }
    }

    private void runAdminBatch(List<String> cmdLines) throws IOException, InterruptedException {
        Path tmp = Files.createTempFile("amr-eq-admin-", ".ps1");

        StringBuilder body = new StringBuilder();
        for (String c : cmdLines) {
            if (c == null || c.isBlank()) continue;
            body.append("Run-Cmd '").append(c.replace("'", "''")).append("'\r\n");
        }

        String script = """
$ErrorActionPreference = 'Stop'

function Run-Cmd([string] $c) {
    cmd.exe /c $c
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

%s
exit 0
""".formatted(body.toString());

        Files.writeString(tmp, script);

        String launcher = """
$p = Start-Process powershell -Verb RunAs -PassThru -Wait -ArgumentList @(
    '-NoProfile','-ExecutionPolicy','Bypass','-File','%s'
)
exit $p.ExitCode
""".formatted(tmp.toAbsolutePath().toString().replace("'", "''"));

        ProcessBuilder pb = new ProcessBuilder(
                "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", launcher
        );

        pb.inheritIO();
        int code = pb.start().waitFor();

        try { Files.deleteIfExists(tmp); } catch (IOException ignored) {}

        if (code != 0) throw new IllegalStateException("Admin PowerShell finished with code " + code);
    }

    private String buildRunAddCommandHKLM(String exePath) {
        String value = "\\\"" + exePath + "\\\"";
        return "reg add \"" + RUN_KEY_HKLM + "\" /v \"" + RUN_VALUE_NAME + "\" /t REG_SZ /d \"" + value + "\" /f";
    }

    private boolean isFirstStart() {
        if (!Files.exists(cfgManager.getConfigPath())) return true;
        String first = props.getProperty(KEY_FIRST);
        if (first == null) return true;
        return "1".equals(first.trim());

    }

    private boolean isTranslateDisabled() {
        try {
            Process p = new ProcessBuilder(
                    "reg",
                    "query",
                    "HKLM\\SOFTWARE\\Policies\\Microsoft\\Edge",
                    "/v", "TranslateEnabled"
            ).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes());
            p.waitFor();
            return out.contains("TranslateEnabled") && (out.contains("0x0") || out.matches("(?s).*\\s0\\s*$"));
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isInPrivateDisabled() {
        try {
            Process p = new ProcessBuilder(
                    "reg", "query",
                    "HKLM\\SOFTWARE\\Policies\\Microsoft\\Edge",
                    "/v", "InPrivateModeAvailability"
            ).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes());
            p.waitFor();
            return out.contains("InPrivateModeAvailability") &&
                    (out.contains("0x1") || out.matches("(?s).*\\s1\\s*$"));
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isRunAutostartEnabled(String exePath) {
        try {
            Process p = new ProcessBuilder(
                    "reg", "query", RUN_KEY_HKLM, "/v", RUN_VALUE_NAME
            ).redirectErrorStream(true).start();

            String out = new String(p.getInputStream().readAllBytes());
            int code = p.waitFor();
            if (code != 0) return false;

            return out.toLowerCase().contains(exePath.toLowerCase());
        } catch (Exception e) {
            return false;
        }
    }

    private String askUrl() {

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Настройка ссылки");
        dialog.setHeaderText("Введите ссылку на электронную очередь для вашего дивизиона");

        ButtonType btnDv = new ButtonType("Дальний Восток", ButtonBar.ButtonData.LEFT);
        ButtonType btnCen = new ButtonType("Центральный", ButtonBar.ButtonData.LEFT);
        ButtonType btnUral = new ButtonType("Урал", ButtonBar.ButtonData.LEFT);
        ButtonType btnOk = new ButtonType("Ввод", ButtonBar.ButtonData.LEFT);

        dialog.getDialogPane().getButtonTypes().addAll(
                btnDv,
                btnCen,
                btnUral,
                btnOk
        );
        dialog.getDialogPane().setStyle(
                "-fx-button-default: false; " +
                        "-fx-alignment: center; " +
                        "-fx-spacing: 10;"
        );

        TextField customUrlField = new TextField();
        customUrlField.setPromptText("Введите полный URL");

        VBox content = new VBox(10);
        content.setPadding(new Insets(10));
        content.getChildren().addAll(
                new Label("Выберите вариант или введите свой URL:"),
                customUrlField
        );
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(btnType -> {
            if (btnType.equals(btnDv)) {
                return presetsUrls[0];
            } else if (btnType.equals(btnCen)) {
                return presetsUrls[1];
            } else if (btnType.equals(btnUral)) {
                return presetsUrls[2];
            } else if (btnType.equals(btnOk)) {
                String customUrl = customUrlField.getText().trim();
                if (customUrl.isEmpty()) {
                    UiDialog.showWarningDialog(null, "Ошибка","Выберите один из вариантов или введи свой!", null);
                    return null;
                }
                return customUrl;
            }
            return null;
        });

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) return null;

        String url = result.get().trim();
        if (url.isEmpty()) return null;

        props.setProperty(KEY_URL, url);
        props.setProperty(KEY_FIRST, "0");
        cfgManager.save(props);

        return url;
    }

    private Screen chooseSecondaryOrPrimary() {
        List<Screen> screens = Screen.getScreens();
        Screen primary = Screen.getPrimary();
        if (screens.size() <= 1) return primary;

        Rectangle2D pb = primary.getBounds();

        return screens.stream()
                .filter(s -> !s.equals(primary))
                .max(Comparator
                        .comparingDouble((Screen s) -> Math.abs(s.getBounds().getMinX() - pb.getMinX()))
                        .thenComparingDouble(s -> Math.abs(s.getBounds().getMinY() - pb.getMinY())))
                .orElse(primary);
    }

    private String resolveExePath() {
        String p = System.getProperty("jpackage.app-path");
        if (p != null && !p.isBlank()) return p;

        return ProcessHandle.current().info().command().orElseThrow(
                () -> new IllegalStateException("Can't resolve executable path")
        );
    }

    private boolean isPackagedExe() {
        String p = System.getProperty("jpackage.app-path");
        if (p != null && p.toLowerCase().endsWith(".exe")) return true;

        String cmd = ProcessHandle.current().info().command().orElse("").toLowerCase();
        return cmd.endsWith(".exe") && !cmd.endsWith("\\java.exe") && !cmd.endsWith("\\javaw.exe");
    }
}