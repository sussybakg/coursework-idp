package org.coursework.client.user;

import org.coursework.client.network.JsonField;
import org.coursework.network.protocol.Response;

/** Результат операции, как его видит интерфейс: успех или текст ошибки от сервера. */
public record OperationResult(boolean success, String message, String data) {

    public static OperationResult from(Response response) {
        return new OperationResult(response.isSuccess(), response.getMessage(), response.getData());
    }

    /**
     * Заменяет data (JSON-объект) значением одного его поля, чтобы остальной код не знал о формате ответа.
     * Отказ сервера возвращается без изменений; нечитаемый успешный ответ становится ошибкой с понятным текстом.
     */
    public OperationResult unwrap(String field) {
        if (!success) return this;
        try {
            return new OperationResult(true, message, JsonField.required(data, field));
        } catch (IllegalArgumentException e) {
            return new OperationResult(false, "Неожиданный ответ сервера: " + e.getMessage(), null);
        }
    }
}
