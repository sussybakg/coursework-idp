package org.coursework.client.network;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

/** Транспорт: отправить запрос и получить ответ. Ничего не знает ни о пользователях, ни об интерфейсе. */
public interface Connection extends AutoCloseable {

    /** @param payload содержимое файла или null
     *  @throws ConnectionException если обмен с сервером не удался */
    Response send(Operation operation, String data, byte[] payload);

    default Response send(Operation operation, String data) {
        return send(operation, data, null);
    }

    boolean isConnected();

    @Override
    void close();
}
