package org.coursework.client.ui.common;

import javafx.geometry.Insets;
import javafx.scene.control.Label;

public class StatusLabel extends Label {
    public StatusLabel() {
        setWrapText(true);
        visibleProperty().bind(textProperty().isNotEmpty());
        managedProperty().bind(visibleProperty());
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

    public void showNeutral(String message) {
        show(message, "-color-fg-muted");
    }

    private void show(String message, String color) {
        setStyle("-fx-text-fill: " + color + ";");
        setText(message);
    }
}
