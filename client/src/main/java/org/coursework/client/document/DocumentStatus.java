package org.coursework.client.document;

import org.coursework.client.network.JsonField;

/**
 * Состояние обработки документа на сервере: {"status": "PROCESSING", "textSource": "OCR"}.
 * textSource необязателен: по нему видно, что сохранённый текст получен именно распознаванием.
 */
public record DocumentStatus(String state, String textSource) {

    /** @throws IllegalArgumentException если ответ не JSON или в нём нет поля status */
    public static DocumentStatus parse(String json) {
        return new DocumentStatus(
                JsonField.required(json, "status").toUpperCase(),
                JsonField.optional(json, "textSource").toUpperCase());
    }

    public boolean isProcessing() { return "PROCESSING".equals(state); }

    public boolean isProcessed() { return "PROCESSED".equals(state); }

    public boolean isFailed() { return "FAILED".equals(state); }

    /** Обработан и текст получен через OCR: анализ с ocrRequired = true выполнится сразу. */
    public boolean hasOcrText() { return isProcessed() && "OCR".equals(textSource); }
}
