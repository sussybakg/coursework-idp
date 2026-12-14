package org.coursework.client.document;

import org.coursework.client.network.JsonField;

public record DocumentStatus(String state, boolean ocrReady) {
    public static DocumentStatus parse(String json) {
        return new DocumentStatus(
                JsonField.required(json, "status").toUpperCase(),
                Boolean.parseBoolean(JsonField.required(json, "ocrReady")));
    }

    public boolean isProcessing() { return "PROCESSING".equals(state); }
}
