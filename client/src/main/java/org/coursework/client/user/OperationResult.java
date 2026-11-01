package org.coursework.client.user;

import org.coursework.network.protocol.Response;

/** Результат операции, как его видит интерфейс: успех или текст ошибки от сервера. */
public record OperationResult(boolean success, String message, String data) {

    public static OperationResult from(Response response) {
        return new OperationResult(response.isSuccess(), response.getMessage(), response.getData());
    }
}
