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
        return OperationResult.from(connection.send(Operation.CLASSIFY, analysis(storageKey, ocr)));
    }

    @Override
    public OperationResult extractValues(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.EXTRACT_VALUES, analysis(storageKey, ocr)));
    }

    @Override
    public OperationResult extractText(String storageKey, boolean ocr, boolean refreshText) {
        String body = JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr, "refreshText", refreshText));
        return OperationResult.from(connection.send(Operation.EXTRACT_TEXT, body)).unwrap("text");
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
        if (!response.success()) return StatusResult.failure(response.message());
        try {
            return new StatusResult(true, response.message(), DocumentStatus.parse(response.data()));
        } catch (IllegalArgumentException e) {
            return StatusResult.failure("Неожиданный ответ сервера: " + e.getMessage());
        }
    }

    @Override
    public OperationResult createReport(String storageKey, boolean ocr) {
        return OperationResult.from(connection.send(Operation.CREATE_REPORT, analysis(storageKey, ocr))).unwrap("id");
    }

    @Override
    public List<ReportInfo> listReports() {
        Response response = connection.send(Operation.GET_REPORT_LIST, "");
        if (!response.success()) throw new IllegalStateException(response.message());
        return DocumentJson.parseReports(response.data());
    }

    @Override
    public OperationResult deleteReport(long reportId) {
        return OperationResult.from(connection.send(Operation.DELETE_REPORT, JsonObject.of(Map.of("id", reportId))));
    }

    @Override
    public DownloadResult exportReport(long reportId) {
        Response response = connection.send(Operation.EXPORT, JsonObject.of(Map.of("id", reportId)));
        if (!response.success()) return DownloadResult.failure(response.message());
        byte[] content = response.payload();
        if (content == null || content.length == 0) return DownloadResult.failure("Сервер не передал файл отчёта");
        return new DownloadResult(true, response.message(), response.data(), content);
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
}
