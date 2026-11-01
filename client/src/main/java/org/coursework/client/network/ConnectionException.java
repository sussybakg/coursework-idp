package org.coursework.client.network;

/** Не удалось обменяться данными с сервером (нет связи, обрыв, таймаут). Ответы сервера с ошибкой сюда не относятся. */
public class ConnectionException extends RuntimeException {
    public ConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
