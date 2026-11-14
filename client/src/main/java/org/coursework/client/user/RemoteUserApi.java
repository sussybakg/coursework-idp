package org.coursework.client.user;

import org.coursework.client.network.Connection;
import org.coursework.client.network.ConnectionException;
import org.coursework.client.network.JsonObject;
import org.coursework.network.protocol.Operation;

import java.util.Map;

/** Реализация {@link UserApi} поверх протокола: формирует тело запроса и разбирает ответ. */
public class RemoteUserApi implements UserApi {
    private final Connection connection;

    public RemoteUserApi(Connection connection) {
        this.connection = connection;
    }

    @Override
    public OperationResult login(String username, String password) {
        return send(Operation.LOGIN, JsonObject.of(Map.of("username", username, "password", password)));
    }

    @Override
    public OperationResult logout() {
        return send(Operation.LOGOUT, null);
    }

    @Override
    public OperationResult register(String username, String password) {
        return send(Operation.REGISTER, JsonObject.of(Map.of("username", username, "password", password))).unwrap("id");
    }

    @Override
    public OperationResult deleteUser(String username) {
        return send(Operation.DELETE_USER, JsonObject.of(Map.of("username", username)));
    }

    @Override
    public void disconnect() {
        if (!connection.isConnected()) return;       // соединять только ради отключения незачем
        try {
            connection.send(Operation.DISCONNECT, null);
        } catch (ConnectionException ignored) {
            // сервер всё равно закроет сеанс сам
        } finally {
            connection.close();
        }
    }

    private OperationResult send(Operation operation, String data) {
        return OperationResult.from(connection.send(operation, data));
    }
}
