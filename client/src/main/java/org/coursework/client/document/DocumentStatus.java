package org.coursework.client.document;

import org.coursework.client.network.JsonField;

public record DocumentStatus(String state, String textSource) {
    public static DocumentStatus parse(String json) {
        return new DocumentStatus(
                JsonField.required(json, "status").toUpperCase(),
                JsonField.optional(json, "textSource").toUpperCase());
    }

    public boolean isProcessing() { return "PROCESSING".equals(state); }

    public boolean isProcessed() { return "PROCESSED".equals(state); }

    public boolean isFailed() { return "FAILED".equals(state); }

    public boolean hasOcrText() { return isProcessed() && "OCR".equals(textSource); }
}
