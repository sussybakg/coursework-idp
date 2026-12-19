package org.coursework.client.network;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

public interface Connection extends AutoCloseable {
    Response send(Operation operation, String data, byte[] payload);

    default Response send(Operation operation, String data) {
        return send(operation, data, null);
    }

    boolean isConnected();

    default void abort() { close(); }

    @Override
    void close();
}
