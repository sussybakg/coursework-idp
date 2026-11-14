package org.coursework.client.user;

import org.coursework.client.network.ConnectionException;

/**
 * Операции с пользователями. Отказы сервера (неверный пароль, нет прав) возвращаются как
 * {@link OperationResult} с success = false; проблемы связи — исключением {@link ConnectionException}.
 */
public interface UserApi {
    OperationResult login(String username, String password);

    OperationResult logout();

    /** При успехе в data лежит id нового пользователя (клиент достаёт его из JSON ответа). */
    OperationResult register(String username, String password);

    OperationResult deleteUser(String username);

    /** Корректно закрыть сеанс на сервере. Ошибок не бросает: при выходе из программы они не важны. */
    void disconnect();
}
