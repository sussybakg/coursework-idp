package org.coursework.client.document;

import org.coursework.client.network.Connection;
import org.coursework.client.network.JsonObject;
import org.coursework.client.user.OperationResult;
import org.coursework.network.protocol.Operation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

public class RemoteDocumentApi implements DocumentApi {
    private final Connection connection;
    private final long maxFileBytes;

    public RemoteDocumentApi(Connection connection, long maxFileBytes) {
        this.connection = connection;
        this.maxFileBytes = maxFileBytes;
    }

    public OperationResult upload(Path file) {
        try {
            long size = Files.size(file);
            if (size == 0 || size > maxFileBytes)
                return new OperationResult(false, "Недопустимый размер файла", null);
            byte[] content = Files.readAllBytes(file);
            String meta = JsonObject.of(Map.of(
                    "filename", file.getFileName().toString(),
                    "sha256", sha256(content)));
            return OperationResult.from(connection.send(Operation.UPLOAD, meta, content));
        } catch (IOException e) {
            return new OperationResult(false, "Не удалось прочитать файл: " + e.getMessage(), null);
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);     // SHA-256 есть в любой JVM
        }
    }
}
