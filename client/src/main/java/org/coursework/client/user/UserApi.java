package org.coursework.client.user;

public interface UserApi {
    OperationResult login(String username, String password);

    OperationResult logout();

    OperationResult register(String username, String password, String role);

    UserListResult list();

    OperationResult update(String username, String newUsername, String role, String password);

    OperationResult deleteUser(String username);

    void disconnect();
}
