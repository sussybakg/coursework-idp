package org.coursework.client.ui.settings;

import java.util.List;

final class EnvReference {
    record Variable(String name, String defaultValue, String description) {}

    static final List<Variable> VARIABLES = List.of(
            new Variable("SERVER_ADDRESS", "localhost", "Клиент: адрес сервера"),
            new Variable("SERVER_PORT", "6666", "Клиент и сервер: порт подключения"),
            new Variable("CONNECT_TIMEOUT", "3000", "Клиент: ожидание подключения, мс"),
            new Variable("READ_TIMEOUT", "300000", "Клиент: ожидание ответа, мс"));

    private EnvReference() {}
}
