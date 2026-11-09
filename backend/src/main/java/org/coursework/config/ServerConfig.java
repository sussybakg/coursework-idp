package org.coursework.config;

import io.github.cdimascio.dotenv.Dotenv;
import lombok.AccessLevel;
import lombok.Getter;
import org.coursework.exception.BadEnvVariableException;
import org.coursework.exception.ServerException;

import java.nio.charset.Charset;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

@Getter
public class ServerConfig {
    @Getter(AccessLevel.NONE)
    private final Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
    private final String dbUrl;
    private final String dbUsername;
    private final String dbPassword;
    private final boolean showSql;
    private final int serverPort;
    private final int maxUsers;
    private final int soTimeout;
    private final String defaultUsername;
    private final String defaultPassword;
    private final Path storageDir;
    private final Charset documentCharset;
    private final Path detPath;
    private final Path recPath;
    private final Path dictPath;

    public ServerConfig() {
        dbUrl = dotenv.get("DB_URL");
        if (dbUrl == null) {
            throw new BadEnvVariableException("Не задана обязательная переменная окружения DB_URL");
        }
        dbUsername = dotenv.get("DB_USERNAME");
        if (dbUsername == null) {
            throw new BadEnvVariableException("Не задана обязательная переменная окружения DB_USERNAME");
        }
        dbPassword = dotenv.get("DB_PASSWORD");
        if (dbPassword == null) {
            throw new BadEnvVariableException("Не задана обязательная переменная окружения DB_PASSWORD");
        }
        try {
            showSql = Boolean.parseBoolean(dotenv.get("HIBERNATE_SHOW_SQL", "false"));
            serverPort = Integer.parseInt(dotenv.get("SERVER_PORT", "6666"));
            maxUsers = Integer.parseInt(dotenv.get("MAX_USERS", "5"));
            soTimeout = Integer.parseInt(dotenv.get("SO_TIMEOUT", "120000"));
            defaultUsername = dotenv.get("DEFAULT_USERNAME", "admin");
            defaultPassword = dotenv.get("DEFAULT_PASSWORD", "adminpass");
            storageDir = Path.of(dotenv.get("STORAGE_DIR", "uploads")).toAbsolutePath().normalize();
            documentCharset = Charset.forName(dotenv.get("DOCUMENT_CHARSET", "UTF-8"));

            detPath = Path.of(dotenv.get("DET_PATH", "ocr_models/det.onnx")).toAbsolutePath().normalize();
            recPath = Path.of(dotenv.get("REC_PATH", "ocr_models/rec.onnx")).toAbsolutePath().normalize();
            dictPath = Path.of(dotenv.get("DICT_PATH", "ocr_models/dict.txt")).toAbsolutePath().normalize();
        } catch (NumberFormatException e) {
            throw new BadEnvVariableException("Не удалось прочитать числовые переменные окружения (неверный формат)");
        } catch (Exception e) {
            throw new BadEnvVariableException("Не удалось прочитать переменные окружения");
        }
    }
}
