package org.coursework.client.document;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.coursework.client.network.Connection;
import org.coursework.client.network.JsonObject;
import org.coursework.client.user.OperationResult;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

/** Реализация {@link DocumentApi} поверх протокола. Форматы тела запросов собраны здесь, в одном месте. */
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
            return OperationResult.from(connection.send(Operation.UPLOAD_DOCUMENT, metadata, content)).unwrap("storageKey");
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
        Response response = connection.send(Operation.DOWNLOAD_DOCUMENT, key(storageKey));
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
        return OperationResult.from(connection.send(Operation.DELETE_DOCUMENT, key(storageKey)));
    }

    @Override
    public OperationResult classify(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.CLASSIFY, analysis(storageKey, ocr)));
    }

    @Override
    public OperationResult extractValues(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.EXTRACT_VALUES, analysis(storageKey, ocr)));
    }

    @Override
    public OperationResult extractText(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.EXTRACT_TEXT, analysis(storageKey, ocr))).unwrap("text");
    }

    @Override
    public OperationResult summarize(String storageKey, boolean ocr, int maxSentences) {
        return OperationResult.from(connection.send(Operation.SUMMARIZE, summarizeBody(storageKey, ocr, maxSentences))).unwrap("summary");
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
        if (!response.isSuccess()) return StatusResult.failure(response.getMessage());
        try {
            return new StatusResult(true, response.getMessage(), DocumentStatus.parse(response.getData()));
        } catch (IllegalArgumentException e) {
            return StatusResult.failure("Неожиданный ответ сервера: " + e.getMessage());
        }
    }

    @Override
    public OperationResult createReport(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.CREATE_REPORT, analysis(storageKey, ocr))).unwrap("id");
    }

    @Override
    public OperationResult listReports() {
        return OperationResult.from(connection.send(Operation.GET_REPORT_LIST, ""));
    }

    @Override
    public DownloadResult exportReport(long reportId) {
        Response response = connection.send(Operation.EXPORT, JsonObject.of(Map.of("id", reportId)));
        if (!response.isSuccess()) return DownloadResult.failure(response.getMessage());
        byte[] content = response.getPayload();
        if (content == null || content.length == 0) return DownloadResult.failure("Сервер не передал файл отчёта");
        return new DownloadResult(true, response.getMessage(), response.getData(), content);
    }

    /** Тело запроса, где нужен только ключ документа: {"storageKey": "..."}. */
    private static String key(String storageKey) {
        return JsonObject.of(Map.of("storageKey", storageKey));
    }

    /** Тело запроса анализа: {"storageKey": "...", "ocrRequired": true|false}. */
    private static String analysis(String storageKey, boolean ocr) {
        return JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr));
    }

    /** Тело запроса суммаризации: {"storageKey": "...", "ocrRequired": true|false, "maxSentences": N}. */
    private static String summarizeBody(String storageKey, boolean ocr, int maxSentences) {
        return JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr, "maxSentences", maxSentences));
    }
}
