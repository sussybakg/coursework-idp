package org.coursework.client.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.nio.file.Files;
import java.nio.file.Path;

public record ClientConfig(String host, int port, int connectTimeoutMs, int readTimeoutMs, long maxFileBytes) {
    public static Path envPath() {
        String override = System.getProperty("app.env.path");
        if (override != null) return Path.of(override).toAbsolutePath().normalize();
        Path local = Path.of(".env").toAbsolutePath();
        return Files.exists(local) ? local : Path.of(System.getProperty("user.home"), ".idp-client.env");
    }

    public static ClientConfig load() {
        Path path = envPath();
        Dotenv env = Dotenv.configure().directory(path.getParent().toString())
                .filename(path.getFileName().toString()).ignoreIfMissing().load();
        return new ClientConfig(
                env.get("SERVER_ADDRESS", "localhost"),
                (int) number(env, "SERVER_PORT", 6666),
                (int) number(env, "CONNECT_TIMEOUT", 3000),
                (int) number(env, "READ_TIMEOUT", 300_000),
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
