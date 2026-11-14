package org.coursework.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.nio.charset.Charset;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.Function;
import org.coursework.exception.BadEnvVariableException;

public record ServerConfig(String dbUrl, String dbUsername, String dbPassword, boolean showSql, int serverPort, int maxUsers, int soTimeout,
                           String defaultUsername, String defaultPassword, Path storageDir, Charset documentCharset, Duration storageGracePeriod,
                           long gcFrequency, int batchLimit) {

	private static final Dotenv DOTENV = Dotenv.configure().ignoreIfMissing().load();

	public static ServerConfig get() {
		return Holder.INSTANCE;
	}

	private static final class Holder {
		private static final ServerConfig INSTANCE = create();
	}

	private static ServerConfig create() {
        // @formatter:off
        return new ServerConfig(
                readRequired("DB_URL"),
                readRequired("DB_USERNAME"),
                readRequired("DB_PASSWORD"),
                readVariable("HIBERNATE_SHOW_SQL", "false", Boolean::parseBoolean),
                readVariable("SERVER_PORT", "6666", Integer::parseInt),
                readVariable("MAX_USERS", "5", Integer::parseInt),
                readVariable("SO_TIMEOUT", "300000", Integer::parseInt),
                readRequired("DEFAULT_USERNAME"),
                readRequired("DEFAULT_PASSWORD"),
                readVariable("STORAGE_DIR","uploads", ServerConfig::toPath),
                readVariable("DOCUMENT_CHARSET", "UTF-8", Charset::forName),
                readVariable("STORAGE_GC_GRACE_PERIOD_HRS", "24", (string) -> Duration.ofHours(Long.parseLong(string))),
                readVariable("STORAGE_GC_FREQUENCY_HRS", "24", Long::parseLong),
                readVariable("STORAGE_GC_BATCH_LIMIT", "10000", Integer::parseInt));
        // @formatter:on

    }

	private static String readRequired(String name) {
		String raw = DOTENV.get(name);
		if (raw == null || raw.isBlank()) {
			throw new BadEnvVariableException("Не задана обязательная переменная окружения " + name);
		}
		return raw;
	}

	private static String readVariable(String name, String defaultValue) {
		String raw = DOTENV.get(name, defaultValue);
		if (raw == null || raw.isBlank()) {
			throw new BadEnvVariableException("Не задана переменная окружения " + name);
		}
		return raw;
	}

	private static <T> T readVariable(String name, String defaultValue, Function<String, T> converter) {
		String raw = readVariable(name, defaultValue);
		try {
			return converter.apply(raw);
		} catch (RuntimeException e) {
			throw new BadEnvVariableException("Не удалось прочитать переменную окружения " + name + ": " + raw, e);
		}
	}

	private static Path toPath(String value) {
		try {
			return Path.of(value).toAbsolutePath().normalize();
		} catch (InvalidPathException e) {
			throw new IllegalArgumentException("Некорректный путь: " + value, e);
		}
	}
}
