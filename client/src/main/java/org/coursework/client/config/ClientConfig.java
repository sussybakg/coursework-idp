package org.coursework.client.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.nio.file.Path;

public record ClientConfig(String host, int port, int connectTimeoutMs, int readTimeoutMs) {
    private static final String DEFAULT_ENV = """
            SERVER_ADDRESS=localhost
            SERVER_PORT=6666
            CONNECT_TIMEOUT=3000
            READ_TIMEOUT=300000
            """;

    public static Path envPath() {
        String override = System.getProperty("app.env.path");
        if (override != null && !override.isBlank()) return Path.of(override).toAbsolutePath().normalize();
        return Path.of(System.getProperty("user.home"), ".idp-client", ".env").toAbsolutePath().normalize();
    }

    public static ClientConfig load() {
        return loadFrom(envPath());
    }

    static ClientConfig loadFrom(Path path) {
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            Files.writeString(path, DEFAULT_ENV, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (FileAlreadyExistsException e) {
            if (!Files.isRegularFile(path)) {
                throw new IllegalStateException("Путь к настройкам не является файлом: " + path, e);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось создать файл настроек: " + path, e);
        }
        Dotenv env = Dotenv.configure().directory(path.getParent().toString())
                .filename(path.getFileName().toString()).load();
        return new ClientConfig(
                env.get("SERVER_ADDRESS", "localhost"),
                (int) number(env, "SERVER_PORT", 6666),
                (int) number(env, "CONNECT_TIMEOUT", 3000),
                (int) number(env, "READ_TIMEOUT", 300_000));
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
