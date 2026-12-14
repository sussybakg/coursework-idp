package org.coursework.client.document;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.coursework.client.network.Connection;
import org.coursework.client.network.DownloadResult;
import org.coursework.client.network.JsonObject;
import org.coursework.client.user.OperationResult;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

public class RemoteDocumentApi implements DocumentApi {
    private final Connection connection;

    public RemoteDocumentApi(Connection connection) {
        this.connection = connection;
    }

    @Override
    public OperationResult upload(Path file) {
        try {
            long size = Files.size(file);
            if (size == 0) return new OperationResult(false, "Файл пустой", null);
            Response limit = connection.send(Operation.GET_UPLOAD_LIMIT, null);
            if (!limit.success()) return OperationResult.from(limit);
            long maxFileBytes;
            try {
                maxFileBytes = Long.parseLong(org.coursework.client.network.JsonField.required(limit.data(), "maxFileBytes"));
                if (maxFileBytes <= 0) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                return new OperationResult(false, "Сервер вернул неверный предел размера файла", null);
            }
            if (size > maxFileBytes) {
                return new OperationResult(false, "Файл больше допустимого размера (" + maxFileBytes + " байт)", null);
            }
            byte[] content = Files.readAllBytes(file);
            String metadata = JsonObject.of(Map.of(
                    "filename", file.getFileName().toString(),
                    "sha256", Sha256.hex(content)));
            return OperationResult.from(connection.send(Operation.UPLOAD_DOCUMENT, metadata, content)).unwrap("storageKey");
        } catch (IOException e) {
            return new OperationResult(false, "Не удалось прочитать файл: " + e.getMessage(), null);
        }
    }

    @Override
    public List<DocumentInfo> list() {
        Response response = connection.send(Operation.GET_DOCUMENT_LIST, "");
        if (!response.success()) {
            throw new IllegalArgumentException(response.message());
        }
        return DocumentJson.parseList(response.data());
    }

    @Override
    public DownloadResult download(String storageKey) {
        Response response = connection.send(Operation.DOWNLOAD_DOCUMENT, key(storageKey));
        if (!response.success()) return DownloadResult.failure(response.message());
        byte[] content = response.payload();
        if (content == null) return DownloadResult.failure("Сервер не передал содержимое файла");
        String expected = DocumentJson.sha256(response.data());
        if (!expected.isEmpty() && !expected.equalsIgnoreCase(Sha256.hex(content))) {
            return DownloadResult.failure("Контрольная сумма не совпала: файл повреждён при передаче");
        }
        return new DownloadResult(true, response.message(), response.data(), content);
    }

    @Override
    public OperationResult delete(String storageKey) {
        return OperationResult.from(connection.send(Operation.DELETE_DOCUMENT, key(storageKey)));
    }

    @Override
    public OperationResult classify(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.CLASSIFY_DOCUMENT, analysis(storageKey, ocr)));
    }

    @Override
    public OperationResult extractValues(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.EXTRACT_FIELDS, analysis(storageKey, ocr)));
    }

    @Override
    public OperationResult extractText(String storageKey, boolean ocr, boolean refreshText) {
        String body = JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr, "refreshText", refreshText));
        return OperationResult.from(connection.send(Operation.EXTRACT_TEXT, body)).unwrap("text");
    }

    @Override
    public OperationResult summarize(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.SUMMARIZE_DOCUMENT, analysis(storageKey, ocr))).unwrap("summary");
    }

    @Override
    public OperationResult summarize(String storageKey, boolean ocr, int maxSentences) {
        return OperationResult.from(connection.send(Operation.SUMMARIZE_DOCUMENT, summarizeBody(storageKey, ocr, maxSentences))).unwrap("summary");
    }

    @Override
    public OperationResult findDuplicates() {
        return OperationResult.from(connection.send(Operation.FIND_DUPLICATES, ""));
    }

    @Override
    public OperationResult startOcr(String storageKey) {
        return OperationResult.from(connection.send(Operation.START_OCR, key(storageKey)));
    }

    @Override
    public StatusResult status(String storageKey) {
        Response response = connection.send(Operation.GET_DOCUMENT_STATUS, key(storageKey));
        if (!response.success()) return StatusResult.failure(response.message());
        try {
            return new StatusResult(true, response.message(), DocumentStatus.parse(response.data()));
        } catch (IllegalArgumentException e) {
            return StatusResult.failure("Неожиданный ответ сервера: " + e.getMessage());
        }
    }

    private static String key(String storageKey) {
        return JsonObject.of(Map.of("storageKey", storageKey));
    }

    private static String analysis(String storageKey, boolean ocr) {
        return JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr));
    }

    private static String summarizeBody(String storageKey, boolean ocr, int maxSentences) {
        return JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr, "maxSentences", maxSentences));
    }

    @Override
    public OperationResult prepare(String key, boolean ocr, boolean refresh) {
        String body = JsonObject.of(Map.of("storageKey", key, "ocrRequired", ocr, "refreshText", refresh));
        return OperationResult.from(connection.send(Operation.PREPARE_TEXT, body));
    }

    @Override
    public OperationResult analyze(String key, boolean ocr) {
        return OperationResult.from(connection.send(Operation.ANALYZE_DOCUMENT, analysis(key, ocr)));
    }

    @Override
    public OperationResult validate(String key, boolean ocr) {
        return OperationResult.from(connection.send(Operation.VALIDATE_FIELDS, analysis(key, ocr)));
    }

    @Override
    public OperationResult statistics() {
        return OperationResult.from(connection.send(Operation.GET_DOCUMENT_STATISTICS, ""));
    }
}
