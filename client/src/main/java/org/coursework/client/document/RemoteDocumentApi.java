package org.coursework.client.document;

import org.coursework.client.network.Connection;
import org.coursework.client.network.JsonObject;
import org.coursework.client.user.OperationResult;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Реализация {@link DocumentApi} поверх протокола. Форматы тела запросов собраны здесь. */
public class RemoteDocumentApi implements DocumentApi {
    private final Connection connection;
    private final long maxFileBytes;

    public RemoteDocumentApi(Connection connection, long maxFileBytes) {
        this.connection = connection;
        this.maxFileBytes = maxFileBytes;
    }

    @Override
    public OperationResult upload(Path file) {
        try {
            long size = Files.size(file);
            if (size == 0) return new OperationResult(false, "Файл пустой", null);
            if (size > maxFileBytes) {
                return new OperationResult(false, "Файл больше допустимого размера (" + maxFileBytes / (1024 * 1024) + " МБ)", null);
            }
            byte[] content = Files.readAllBytes(file);
            String metadata = JsonObject.of(Map.of(
                    "filename", file.getFileName().toString(),
                    "sha256", Sha256.hex(content)));
            return OperationResult.from(connection.send(Operation.UPLOAD_DOCUMENT, metadata, content));
        } catch (IOException e) {
            return new OperationResult(false, "Не удалось прочитать файл: " + e.getMessage(), null);
        }
    }

    @Override
    public List<DocumentInfo> list() {
        Response response = connection.send(Operation.GET_DOCUMENT_LIST, "");
        if (!response.isSuccess()) {
            throw new IllegalArgumentException(response.getMessage());
        }
        return DocumentJson.parseList(response.getData());
    }

    @Override
    public DownloadResult download(String storageKey) {
        Response response = connection.send(Operation.DOWNLOAD_DOCUMENT, storageKey);
        if (!response.isSuccess()) return DownloadResult.failure(response.getMessage());
        byte[] content = response.getPayload();
        if (content == null) return DownloadResult.failure("Сервер не передал содержимое файла");

        String expected = DocumentJson.sha256(response.getData());
        if (!expected.isEmpty() && !expected.equalsIgnoreCase(Sha256.hex(content))) {
            return DownloadResult.failure("Контрольная сумма не совпала: файл повреждён при передаче");
        }
        return new DownloadResult(true, response.getMessage(), response.getData(), content);
    }

    @Override
    public OperationResult delete(String storageKey) {
        return OperationResult.from(connection.send(Operation.DELETE_DOCUMENT, storageKey));
    }

    /** Скачивание, удаление, классификация, извлечение полей и поиск дубликатов принимают storageKey прямо в поле data, без JSON. */
    @Override
    public OperationResult classify(String storageKey) {
        return OperationResult.from(connection.send(Operation.CLASSIFY, storageKey));
    }

    @Override
    public OperationResult extractValues(String storageKey) {
        return OperationResult.from(connection.send(Operation.EXTRACT_VALUES, storageKey));
    }

    @Override
    public OperationResult findDuplicates(String storageKey) {
        return OperationResult.from(connection.send(Operation.FIND_DUPLICATES, storageKey));
    }
}
