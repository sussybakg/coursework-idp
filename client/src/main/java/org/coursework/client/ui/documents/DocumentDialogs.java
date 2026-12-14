package org.coursework.client.ui.documents;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.coursework.client.table.Labels;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.network.protocol.DocumentResults.Statistics;
import org.coursework.network.protocol.DocumentResults.ValidationResult;
import java.util.Map;

final class DocumentDialogs {
    private DocumentDialogs() {}

    static void statistics(Node owner, Statistics data) {
        String title = "Статистика документов";
        int total = data.total();
        var body = new VBox(20, label(title, "heading"));
        if (total == 0) {
            body.getChildren().add(label("Пока нет доступных документов.", "muted"));
        } else {
            body.getChildren().addAll(summary("Всего документов", total),
                    section("По типам", data.byType(), total),
                    section("По состояниям", data.byStatus(), total));
        }
        show(owner, title, body);
    }

    static void validation(Node owner, String filename, ValidationResult data) {
        String title = "Проверка реквизитов";
        var file = label(filename, "meta");
        file.setWrapText(true);
        var body = new VBox(20, new VBox(4, label(title, "heading"), file),
                summary("Извлечено полей", data.fieldCount()));
        var issues = data.issues();
        if (issues.isEmpty()) {
            body.getChildren().add(label("Замечаний по результатам проверки нет", "validation-success"));
        } else {
            var rows = new VBox(12);
            for (var issue : issues) {
                var message = label(issue, "validation-message");
                message.setWrapText(true);
                message.setMinHeight(Label.USE_PREF_SIZE);
                rows.getChildren().add(message);
            }
            var scroll = new ScrollPane(rows);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setMaxHeight(240);
            scroll.getStyleClass().add("validation-list");
            body.getChildren().add(new VBox(12, label("Замечания (" + issues.size() + ")", "app-title"), scroll));
        }
        show(owner, title, body);
    }

    private static HBox summary(String text, int value) {
        var caption = label(text, "strong");
        caption.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caption, Priority.ALWAYS);
        var summary = new HBox(caption, label(String.valueOf(value), "subheading"));
        summary.setAlignment(Pos.CENTER_LEFT);
        summary.getStyleClass().add("statistics-total");
        return summary;
    }

    private static void show(Node owner, String title, VBox body) {
        Dialog<Void> dialog = Dialogs.attach(new Dialog<>(), owner);
        dialog.setTitle(title);
        var pane = dialog.getDialogPane();
        pane.getStyleClass().add("document-results");
        pane.setContent(body);
        var close = new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().add(close);
        pane.lookupButton(close).getStyleClass().add("primary");
        dialog.showAndWait();
    }

    private static VBox section(String title, Map<String, Integer> counts, int total) {
        var group = new VBox(10, label(title, "app-title"));
        for (var entry : counts.entrySet()) {
            int value = entry.getValue();
            double fraction = (double) value / total;
            var name = label(Labels.value(entry.getKey()), "statistics-name");
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            var number = label(String.valueOf(value), "strong");
            number.getStyleClass().add("statistics-count");
            var share = label(Math.round(fraction * 100) + " %", "meta");
            share.getStyleClass().add("statistics-share");
            var row = new HBox(12, name, number, share);
            row.setAlignment(Pos.CENTER_LEFT);
            group.getChildren().add(row);
        }
        return group;
    }

    private static Label label(String text, String style) {
        var label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }
}
