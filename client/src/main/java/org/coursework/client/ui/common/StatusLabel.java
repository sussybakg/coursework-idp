package org.coursework.client.ui.common;

import javafx.scene.control.Label;

public class StatusLabel extends Label {
    public StatusLabel() {
        setWrapText(true);
        visibleProperty().bind(textProperty().isNotEmpty());
        managedProperty().bind(visibleProperty());
    }

    public void showInfo(String message) {
        show(message, "muted");
    }

    public void showError(String message) {
        show(message, "error-text");
    }

    private void show(String message, String color) {
        getStyleClass().setAll("label", "meta", color);
        setText(message);
    }
}
