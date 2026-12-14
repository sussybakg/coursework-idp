package org.coursework.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import org.coursework.exception.system.BadEnvVariableException;

final class EnvReader {
	private static final Dotenv DOTENV = Dotenv.configure().ignoreIfMissing().load();

	private EnvReader() {
	}

	static String optional(String name) {
		return DOTENV.get(name);
	}

	static String required(String name) {
		String raw = optional(name);
		if (raw == null || raw.isBlank()) {
			throw new BadEnvVariableException("Не задана обязательная переменная окружения " + name);
		}
		return raw;
	}

	static <T> T read(String name, String defaultValue, Function<String, T> converter) {
		String raw = DOTENV.get(name, defaultValue);
		if (raw == null || raw.isBlank()) {
			throw new BadEnvVariableException("Не задана переменная окружения " + name);
		}
		try {
			return converter.apply(raw);
		} catch (RuntimeException e) {
			throw new BadEnvVariableException("Не удалось прочитать переменную окружения " + name + ": " + raw, e);
		}
	}

	static Path toPath(String value) {
		try {
			return Path.of(value).toAbsolutePath().normalize();
		} catch (InvalidPathException e) {
			throw new IllegalArgumentException("Некорректный путь: " + value, e);
		}
	}

	static List<Float> toFloatList(String raw) {
		String s = raw.trim();
		if (s.startsWith("[") && s.endsWith("]")) {
			s = s.substring(1, s.length() - 1);
		}
		return Arrays.stream(s.split(",")).map(String::trim).filter(v -> !v.isEmpty()).map(Float::parseFloat).toList();
	}
}
