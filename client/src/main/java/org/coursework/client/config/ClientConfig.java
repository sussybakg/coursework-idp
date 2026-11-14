package org.coursework.client.config;

import io.github.cdimascio.dotenv.Dotenv;

/** Настройки клиента из .env. Все значения имеют разумные значения по умолчанию. */
public record ClientConfig(String host, int port, int connectTimeoutMs, int readTimeoutMs, long maxFileBytes) {

    public static ClientConfig load() {
        Dotenv env = Dotenv.configure().ignoreIfMissing().load();
        return new ClientConfig(
                env.get("SERVER_ADDRESS", "localhost"),
                (int) number(env, "SERVER_PORT", 6666),
                (int) number(env, "CONNECT_TIMEOUT", 3000),
                (int) number(env, "READ_TIMEOUT", 300_000),         // OCR многостраничного PDF может идти минуты; не меньше SO_TIMEOUT сервера
                number(env, "MAX_FILE_BYTES", 20L * 1024 * 1024));
    }

    private static long number(Dotenv env, String key, long defaultValue) {
        String value = env.get(key);
        if (value == null || value.isBlank()) return defaultValue;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Переменная " + key + " должна быть целым числом, а не \"" + value + "\"", e);
        }
    }
}
