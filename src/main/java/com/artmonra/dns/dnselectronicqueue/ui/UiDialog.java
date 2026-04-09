package com.artmonra.dns.dnselectronicqueue.ui;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Optional;

public class UiDialog {
    public static void showFatalErrorAndExit(Window owner, String title, String message, Throwable ex) {
        Runnable r = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(message);
            alert.setContentText(ex != null ? ex.toString() : null);

            alert.initModality(Modality.APPLICATION_MODAL);

            if (owner != null)
                alert.initOwner(owner);

            alert.setOnShown(e -> {
                Stage s = (Stage) alert.getDialogPane().getScene().getWindow();
                s.setAlwaysOnTop(true);
                s.toFront();
            });

            Optional<ButtonType> res = alert.showAndWait();

            Platform.exit();
            System.exit(1);
        };

        if (Platform.isFxApplicationThread()) r.run();
        else Platform.runLater(r);
    }

    public static void showFatalErrorWithActionsAndExit(String title, String header, String details) {
        Runnable r = () -> {
            ButtonType copyBtn = new ButtonType("Копировать", ButtonBar.ButtonData.OTHER);
            ButtonType exitBtn = new ButtonType("Выход", ButtonBar.ButtonData.OK_DONE);

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.setContentText(details);

            alert.getButtonTypes().setAll(copyBtn, exitBtn);

            var result = alert.showAndWait().orElse(exitBtn);

            if (result == copyBtn) {
                ClipboardContent cc = new ClipboardContent();
                cc.putString(title + "\n" + header + "\n\n" + details);
                Clipboard.getSystemClipboard().setContent(cc);

                // После копирования всё равно завершаем (по твоему ТЗ)
                Platform.exit();
                System.exit(1);
            } else {
                Platform.exit();
                System.exit(1);
            }
        };

        if (Platform.isFxApplicationThread()) r.run();
        else Platform.runLater(r);
    }

    public static void showWarningDialog(Window owner, String title, String message, Throwable ex) {
        Runnable r = () -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle(title);
            alert.setHeaderText(message);
            alert.setContentText(ex != null ? ex.toString() : null);

            alert.initModality(Modality.APPLICATION_MODAL);

            if (owner != null)
                alert.initOwner(owner);

            alert.setOnShown(e -> {
                Stage s = (Stage) alert.getDialogPane().getScene().getWindow();
                s.setAlwaysOnTop(true);
                s.toFront();
            });

            Optional<ButtonType> res = alert.showAndWait();
        };

        if (Platform.isFxApplicationThread()) r.run();
        else Platform.runLater(r);
    }
}
