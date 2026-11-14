package org.coursework.client.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Label;

/** Строка состояния: сообщение об успехе или ошибке цветами темы. Общая для всех экранов. */
public class StatusLabel extends Label {

    public StatusLabel() {
        setWrapText(true);
    }

    public StatusLabel(Insets padding) {
        this();
        setPadding(padding);
    }

    public void showInfo(String message) {
        show(message, "-color-success-fg");
    }

    public void showError(String message) {
        show(message, "-color-danger-fg");
    }

    /** Нейтральное сообщение, например «Выполняется запрос…». */
    public void showNeutral(String message) {
        show(message, "-color-fg-muted");
    }

    private void show(String message, String color) {
        setStyle("-fx-text-fill: " + color + ";");
        setText(message);
    }
}
