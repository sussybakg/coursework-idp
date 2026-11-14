package org.coursework.client.document;

/** Ответ на запрос статуса: либо статус, либо текст отказа/ошибки разбора. */
public record StatusResult(boolean success, String message, DocumentStatus status) {

    public static StatusResult failure(String message) {
        return new StatusResult(false, message, null);
    }
}
