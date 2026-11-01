package org.coursework.client.config;

import io.github.cdimascio.dotenv.Dotenv;

/** Настройки клиента из .env. Все значения имеют разумные значения по умолчанию. */
public record ClientConfig(String host, int port, int connectTimeoutMs, int readTimeoutMs) {

    public static ClientConfig load() {
        Dotenv env = Dotenv.configure().ignoreIfMissing().load();
        return new ClientConfig(
                env.get("SERVER_ADDRESS", "localhost"),
                intValue(env, "SERVER_PORT", 6666),
                intValue(env, "CONNECT_TIMEOUT", 3000),
                intValue(env, "READ_TIMEOUT", 10000));
    }

    private static int intValue(Dotenv env, String key, int defaultValue) {
        String value = env.get(key);
        if (value == null || value.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Переменная " + key + " должна быть целым числом, а не \"" + value + "\"", e);
        }
    }
}
