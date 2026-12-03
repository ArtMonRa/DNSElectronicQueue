package com.artmonra.dns.dnselectronicqueue.ui;

import com.artmonra.dns.dnselectronicqueue.io.config.ConfigManager;
import com.artmonra.dns.dnselectronicqueue.io.ResourceManager;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public class OverlayWindow {

    private static final String KEY_MANUAL = "overlay.manual";
    private static final String KEY_ASPECT = "overlay.aspect";
    private static final String KEY_NX = "overlay.nx";
    private static final String KEY_NY = "overlay.ny";
    private static final String KEY_NW = "overlay.nw";

    private final ConfigManager cfg;
    private final ResourceManager res;
    private final Properties props;
    private Screen currentTarget;
    private static final double SAFE_PAD_PCT = 0.02;

    private final String keyOverlayImage;

    private double aspect = 1;
    private final double marginRight;
    private final double marginBottom;

    private final ImageView imageView = new ImageView();
    private Stage stage;

    public OverlayWindow(ConfigManager cfg, ResourceManager res, Properties props, String keyOverlayImage, double marginRight, double marginBottom) {
        this.cfg = cfg;
        this.res = res;
        this.props = props;
        this.keyOverlayImage = keyOverlayImage;
        this.marginRight = marginRight;
        this.marginBottom = marginBottom;
    }

    public Stage build(Screen target, Runnable onExit, Runnable onRecalcMonitors) {
        Rectangle2D vb = safeArea(target.getVisualBounds());

        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);

        StackPane root = new StackPane(imageView);
        root.setStyle("-fx-background-color: transparent;");
        root.setPadding(Insets.EMPTY);

        Scene scene = new Scene(root, 10, 10);
        scene.setFill(Color.TRANSPARENT);

        Stage s = new Stage(StageStyle.TRANSPARENT);
        s.setAlwaysOnTop(true);
        s.setScene(scene);

        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Q, KeyCombination.CONTROL_DOWN),
                onExit
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> {
                    chooseAndSetImage(s);
                }
        );
        scene.getAccelerators().put(
                // alt + ctrl + r
                new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                onRecalcMonitors
        );
        scene.getAccelerators().put(
                // alt + ctrl + shift + r
                new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> onRecalcMonitors.run()
        );

        this.currentTarget = target;

        installOverlayHotkeys(scene);

        s.setOnShown(e -> applySavedOrAutoLayout(s, target));

        loadOrAskFirstTime(s);
        applySavedOrAutoLayout(s, target);

        this.stage = s;
        return s;
    }

    public void show() {
        if (stage != null) stage.show();
    }

    public void close() {
        if (stage != null) stage.close();
    }

    public void relocateTo(Screen target) {
        if (stage == null) return;
        this.currentTarget = target;
        applySavedOrAutoLayout(stage, target);
    }

    private void loadOrAskFirstTime(Stage owner) {
        String imgPath = props.getProperty(keyOverlayImage);

        if (imgPath != null) {
            Path p = Path.of(imgPath);
            if (Files.exists(p)) {
                Image img = new Image(p.toUri().toString());
                imageView.setImage(img);

                return;
            }
        }
        chooseAndSetImage(owner);
    }

    private void installOverlayHotkeys(Scene scene) {
        final double moveStep = 10;
        final double moveFine = 1;
        final double sizeStep = 10;
        final double sizeFine = 1;

        // positionX- (left ctrl alt)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.LEFT, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> nudge(-moveStep, 0, 0, 0)
        );

        // positionX+ (right ctrl alt)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.RIGHT, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> nudge(moveStep, 0, 0, 0)
        );

        // positionY- (up ctrl alt)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.UP, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> nudge(0, -moveStep, 0, 0)
        );

        // positionY+ (down ctrl alt)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.DOWN, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> nudge(0, moveStep, 0, 0)
        );

        // positionX-- (left ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.LEFT, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> nudge(-moveFine, 0, 0, 0)
        );

        // positionX++ (right ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.RIGHT, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> nudge(moveFine, 0, 0, 0)
        );

        // positionY++ (up ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.UP, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> nudge(0, -moveFine, 0, 0)
        );

        // positionY-- (down ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.DOWN, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> nudge(0, moveFine, 0, 0)
        );

        // size+ (= ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.EQUALS, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> nudge(0, 0, sizeFine, sizeFine * (aspect))
        );

        // size- (- ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.MINUS, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN, KeyCombination.SHIFT_DOWN),
                () -> nudge(0, 0, -sizeFine, -sizeFine * (aspect))
        );

        // size++ (= ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.EQUALS, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> nudge(0, 0, sizeStep, sizeStep * (aspect))
        );

        // size-- (- ctrl alt shift)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.MINUS, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> nudge(0, 0, -sizeStep, -sizeStep * (aspect))
        );

        // reset (0)
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.DIGIT0, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN),
                () -> resetManualLayout(currentTarget)
        );
    }

    private void applyLayout(Stage s, Rectangle2D vb) {
        double vbw = vb.getWidth();
        double vbh = vb.getHeight();

        aspect = safeAspect();

        double width, height, x, y;

        if (vbw < vbh) {
            width = vbw / 2.6;
            height = width * aspect;
            x = vb.getMinX() + vbw - width - marginRight;
            y = vb.getMinY() + vbh - height - marginBottom * 10;
        } else {
            width = vbw / 5.6;
            height = width * aspect;
            x = vb.getMinX() + (vbw * .5) - width - marginRight;
            y = vb.getMinY() + vbh - height - marginBottom;
        }

        s.setWidth(width);
        s.setHeight(height);
        s.setX(x);
        s.setY(y);

        imageView.setFitWidth(width);
        imageView.setFitHeight(height);
    }

    private void applySavedOrAutoLayout(Stage s, Screen target) {
        Rectangle2D vb = safeArea(target.getVisualBounds());
        aspect = safeAspect();

        boolean manual = "1".equals(props.getProperty(KEY_MANUAL, "0"));
        if (!manual) {
            applyLayout(s, vb);
            return;
        }

        try {
            double nx = Double.parseDouble(props.getProperty(KEY_NX));
            double ny = Double.parseDouble(props.getProperty(KEY_NY));
            double nw = Double.parseDouble(props.getProperty(KEY_NW));

            double w = clamp(nw, 0.001, 1) * vb.getWidth();
            double h = w * aspect;

            double x = vb.getMinX() + clamp(nx, 0, 1) * vb.getWidth();
            double y = vb.getMinY() + clamp(ny, 0, 1) * vb.getHeight();

            x = clamp(x, vb.getMinX(), vb.getMaxX() - w);
            y = clamp(y, vb.getMinY(), vb.getMaxY() - h);

            s.setWidth(w);
            s.setHeight(h);
            s.setX(x);
            s.setY(y);

            imageView.setFitWidth(w);
            imageView.setFitHeight(h);
        } catch (Exception e) {
            applyLayout(s, vb);
        }
    }

    private double safeAspect() {
        double a = 1.0;

        Image img = imageView.getImage();
        if (img != null && img.getWidth() > 0 && img.getHeight() > 0) {
            a = img.getHeight() / img.getWidth();
        } else if (props.containsKey(KEY_ASPECT)) {
            try {
                a = Double.parseDouble(props.getProperty(KEY_ASPECT));
            } catch (Exception ignored) {}
        }

        if (!Double.isFinite(a) || a <= 0.0001 || a > 1000) a = 1.0;
        return a;
    }

    private void saveManualLayout(Screen target) {
        if (stage == null) return;

        Rectangle2D vb = safeArea(target.getVisualBounds());

        double nx = (stage.getX() - vb.getMinX()) / vb.getWidth();
        double ny = (stage.getY() - vb.getMinY()) / vb.getHeight();
        double nw = stage.getWidth() / vb.getWidth();

        nx = clamp(nx, 0, 1);
        ny = clamp(ny, 0, 1);
        nw = clamp(nw, 0.001, 1);

        props.setProperty(KEY_NX, Double.toString(nx));
        props.setProperty(KEY_NY, Double.toString(ny));
        props.setProperty(KEY_NW, Double.toString(nw));

        cfg.save(props);
    }

    private void resetManualLayout(Screen target) {
        props.remove(KEY_MANUAL);
        props.remove(KEY_NX);
        props.remove(KEY_NY);
        props.remove(KEY_NW);
        cfg.save(props);

        if (stage != null)
            applyLayout(stage, safeArea(target.getVisualBounds()));
    }

    private void chooseAndSetImage(Stage owner) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Выберите изображение для оверлея");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image", "*.png", "*.jpg", "*.jpeg", "*.webp")
        );

        File file = fc.showOpenDialog(owner);
        if (file == null) return;

        String ext = detectExt(file.getName());
        Path target = res.getResourcePath().resolve("overlay" + ext);

        try {
            Files.copy(file.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            props.setProperty(keyOverlayImage, target.toAbsolutePath().toString());

            Image img = new Image(target.toUri().toString());
            imageView.setImage(img);

            aspect = (img.getWidth() > 0) ? (img.getHeight() / img.getWidth()) : 1.0;
            props.setProperty(KEY_ASPECT, Double.toString(aspect));
            cfg.save(props);

            if (stage != null && currentTarget != null) {
                applySavedOrAutoLayout(stage, currentTarget);
            }
        } catch (IOException ex) {
            System.err.println("Can't copy image: " + ex.getMessage());
        }
    }

    private static String detectExt(String name) {
        String lower = name.toLowerCase();
        int dot = lower.lastIndexOf('.');
        if (dot >= 0 && dot < lower.length() - 1) {
            String e = lower.substring(dot);
            if (e.equals(".png") || e.equals(".jpg") || e.equals(".jpeg") || e.equals(".webp")) return e;
        }
        return ".png";
    }

    private void nudge(double dx, double dy, double dw, double dh) {
        if (stage == null) return;
        if (currentTarget == null) currentTarget = Screen.getPrimary();

        aspect = safeAspect();
        Rectangle2D vb = safeArea(currentTarget.getVisualBounds());

        props.setProperty(KEY_MANUAL, "1");

        double x = stage.getX() + dx;
        double y = stage.getY() + dy;

        double w = stage.getWidth() + dw;
        double h;

        double minW = 30;
        double minH = 30;
        w = Math.max(w, minW);
        h = Math.max(minH, w * aspect);

        x = clamp(x, vb.getMinX(), vb.getMaxX() - w);
        y = clamp(y, vb.getMinY(), vb.getMaxY() - h);

        stage.setX(x);
        stage.setY(y);
        stage.setWidth(w);
        stage.setHeight(h);

        imageView.setFitWidth(w);
        imageView.setFitHeight(h);

        saveManualLayout(currentTarget);
    }

    private double clamp(double v, double min, double max) {
        return v < min ? min : Math.min(v, max);
    }

    public Stage getStage() {
        return this.stage;
    }

    public Rectangle2D safeArea(Rectangle2D vb) {
        double padX = vb.getWidth() * 0.02;  // 2%
        double padY = vb.getHeight() * 0.02; // 2%
        return new Rectangle2D(
                vb.getMinX() + padX,
                vb.getMinY() + padY,
                vb.getWidth() - padX * 2,
                vb.getHeight() - padY * 2
        );
    }
}
