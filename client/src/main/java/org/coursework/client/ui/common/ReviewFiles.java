package org.coursework.client.ui.common;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javafx.scene.Node;
import javafx.stage.FileChooser;
import org.coursework.client.document.DownloadResult;
import org.coursework.client.user.OperationResult;

public final class ReviewFiles {
    private ReviewFiles() {}

    public static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }

    public static Path choose(Node anchor, String title, String name) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        if (name != null) chooser.setInitialFileName(safeName(name));
        var window = anchor.getScene().getWindow();
        var file = name == null ? chooser.showOpenDialog(window) : chooser.showSaveDialog(window);
        return file == null ? null : file.toPath();
    }

    public static OperationResult deliver(DownloadResult file, String name, Path target) {
        if (!file.success()) return new OperationResult(false, file.message(), null);
        try {
            if (target != null) {
                Files.write(target, file.content());
                return new OperationResult(true, "Файл сохранён", null);
            }
            Path directory = Files.createTempDirectory("idp-open-");
            directory.toFile().deleteOnExit();
            Path temporary = directory.resolve(safeName(name));
            temporary.toFile().deleteOnExit();
            Files.write(temporary, file.content());
            return open(temporary);
        } catch (IOException | RuntimeException e) {
            return new OperationResult(false, "Не удалось подготовить файл. " + e.getMessage(), null);
        }
    }

    public static OperationResult open(Path file) {
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                return new OperationResult(false, "Открытие файлов в системе недоступно.", null);
            }
            Desktop.getDesktop().open(file.toFile());
            return new OperationResult(true, "Файл открыт в системе", null);
        } catch (IOException | RuntimeException e) {
            return new OperationResult(false, "Не удалось открыть файл в системе. " + e.getMessage(), null);
        }
    }

    private static String safeName(String name) {
        String clean = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").strip();
        return clean.isBlank() || clean.equals(".") || clean.equals("..") ? "document" : clean;
    }
}
