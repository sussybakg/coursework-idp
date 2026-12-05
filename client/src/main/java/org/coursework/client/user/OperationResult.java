package org.coursework.client.user;

import org.coursework.client.network.JsonField;
import org.coursework.network.protocol.Response;

public record OperationResult(boolean success, String message, String data) {
    public static OperationResult from(Response response) {
        return new OperationResult(response.success(), response.message(), response.data());
    }

    public OperationResult unwrap(String field) {
        if (!success) return this;
        try {
            return new OperationResult(true, message, JsonField.required(data, field));
        } catch (IllegalArgumentException e) {
            return new OperationResult(false, "Неожиданный ответ сервера: " + e.getMessage(), null);
        }
    }
}
