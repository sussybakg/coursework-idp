package org.coursework.config;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.Duration;

public record ServerConfig(String dbUrl, String dbUsername, String dbPassword, boolean showSql, int serverPort, int maxUsers, int soTimeout,
    String defaultUsername, String defaultPassword, Path storageDir, Path reportsDir, Charset documentCharset, Duration storageGracePeriod, long gcFrequency,
    int batchLimit) {
	public static long maxFileBytes() {
		return EnvReader.read("MAX_FILE_BYTES", "20971520", raw -> {
			long bytes = Long.parseLong(raw);
			if (bytes <= 0)
				throw new IllegalArgumentException("Лимит должен быть положительным");
			return bytes;
		});
	}

	public static ServerConfig get() {
		return Holder.INSTANCE;
	}

	private static final class Holder {
		private static final ServerConfig INSTANCE = create();
	}

	private static ServerConfig create() {
		return new ServerConfig(dbUrlOrDefault(), EnvReader.required("DB_USERNAME"), EnvReader.required("DB_PASSWORD"), EnvReader.read("HIBERNATE_SHOW_SQL",
		    "false", Boolean::parseBoolean), EnvReader.read("SERVER_PORT", "6666", Integer::parseInt), EnvReader.read("MAX_USERS", "5",
		        Integer::parseInt), EnvReader.read("SO_TIMEOUT", "300000", Integer::parseInt), EnvReader.required("DEFAULT_USERNAME"), EnvReader
		            .required("DEFAULT_PASSWORD"), EnvReader.read("STORAGE_DIR", "uploads", EnvReader::toPath), EnvReader.read("REPORTS_DIR", "reports",
		                EnvReader::toPath), EnvReader.read("DOCUMENT_CHARSET", "UTF-8", Charset::forName), EnvReader.read("STORAGE_GC_GRACE_PERIOD_MINUTES",
		                    "1440", (string) -> Duration.ofMinutes(Long.parseLong(string))), EnvReader.read("STORAGE_GC_FREQUENCY_MINUTES", "1440",
		                        Long::parseLong), EnvReader.read("STORAGE_GC_BATCH_LIMIT", "10000", Integer::parseInt));
	}

	private static String dbUrlOrDefault() {
		String explicitUrl = EnvReader.optional("DB_URL");
		if (explicitUrl != null && !explicitUrl.isBlank())
			return explicitUrl;
		int port = EnvReader.read("DB_PORT", "5432", Integer::parseInt);
		String database = EnvReader.read("DB_NAME", "coursework_idp", String::strip);
		return "jdbc:postgresql://127.0.0.1:" + port + "/" + database;
	}
}
