package org.coursework.client.network;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

/** Транспорт: отправить запрос и получить ответ. Ничего не знает ни о пользователях, ни об интерфейсе. */
public interface Connection extends AutoCloseable {

    /** @throws ConnectionException если обмен с сервером не удался */
    Response send(Operation operation, String data);

    boolean isConnected();

    @Override
    void close();
}
