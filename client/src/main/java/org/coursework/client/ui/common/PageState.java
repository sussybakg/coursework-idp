package org.coursework.client.ui.common;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableStringValue;

public final class PageState {
    private final SimpleStringProperty summary = new SimpleStringProperty("");
    private final SimpleStringProperty status = new SimpleStringProperty("Готов");
    private final SimpleStringProperty tone = new SimpleStringProperty("success");

    public ObservableStringValue summary() { return summary; }
    public ObservableStringValue status() { return status; }
    public ObservableStringValue tone() { return tone; }

    public void summary(String value) { summary.set(value); }

    public void status(String value, String style) {
        status.set(value);
        tone.set(style);
    }

    public void busy(boolean busy) {
        if (busy) status("В обработке", "warning");
        else ready();
    }

    public void ready() { status("Готов", "success"); }
    public void error() { status("Ошибка", "error"); }
}
