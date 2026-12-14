package org.coursework.client.user;

import org.coursework.client.network.Connection;
import org.coursework.client.network.ConnectionException;
import org.coursework.client.network.JsonObject;
import org.coursework.network.protocol.Operation;

import java.util.List;
import java.util.Map;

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
    public OperationResult register(String username, String password, String role) {
        return send(Operation.CREATE_USER, JsonObject.of(Map.of("username", username, "password", password, "role", role))).unwrap("id");
    }

    @Override
    public UserListResult list() {
        OperationResult result = send(Operation.GET_USER_LIST, null);
        if (!result.success()) return new UserListResult(false, result.message(), List.of());
        try {
            return new UserListResult(true, result.message(), parseUsers(result.data()));
        } catch (RuntimeException e) {
            return new UserListResult(false, "Неожиданный ответ сервера: " + e.getMessage(), List.of());
        }
    }

    @Override
    public OperationResult update(String username, String newUsername, String role, String password) {
        Map<String, String> fields = new java.util.LinkedHashMap<>();
        fields.put("username", username);
        if (newUsername != null && !newUsername.isBlank()) fields.put("newUsername", newUsername);
        if (role != null && !role.isBlank()) fields.put("role", role);
        if (password != null && !password.isEmpty()) fields.put("password", password);
        return send(Operation.UPDATE_USER, JsonObject.of(fields));
    }

    private static List<UserInfo> parseUsers(String json) {
        List<UserInfo> users = new java.util.ArrayList<>();
        try {
            for (tools.jackson.databind.JsonNode item : new tools.jackson.databind.ObjectMapper().readTree(json)) {
                users.add(new UserInfo(item.path("id").asLong(0), item.path("username").asString(""),
                        item.path("role").asString(""), item.path("active").isBoolean() ? item.path("active").asBoolean() : null,
                        item.path("lastLogin").asString("")));
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("не удалось разобрать список пользователей", e);
        }
        return users;
    }

    @Override
    public OperationResult deleteUser(String username) {
        return send(Operation.DELETE_USER, JsonObject.of(Map.of("username", username)));
    }

    @Override
    public void disconnect() {
        if (!connection.isConnected()) return;
        try {
            connection.send(Operation.DISCONNECT, null);
        } catch (ConnectionException ignored) {
        } finally {
            connection.close();
        }
    }

    private OperationResult send(Operation operation, String data) {
        return OperationResult.from(connection.send(operation, data));
    }
}
