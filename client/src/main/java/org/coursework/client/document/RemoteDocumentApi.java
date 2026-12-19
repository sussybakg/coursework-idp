package org.coursework.client.document;

import java.io.IOException;
import java.nio.file.Files;
import org.coursework.client.network.ApiResult;
import org.coursework.network.protocol.DocumentResults.*;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.ExtractedField;
import org.coursework.model.dto.document.DocumentDTO;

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
    public ApiResult<Classification> classify(String storageKey, boolean ocr) {
        return ApiResult.decode(connection.send(Operation.CLASSIFY_DOCUMENT, analysis(storageKey, ocr)), Classification.class);
    }

    @Override
    public ApiResult<ExtractedField[]> extractValues(String storageKey, boolean ocr) {
        return ApiResult.decode(connection.send(Operation.EXTRACT_FIELDS, analysis(storageKey, ocr)), ExtractedField[].class);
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
    public ApiResult<DocumentDTO[]> findDuplicates() {
        return ApiResult.decode(connection.send(Operation.FIND_DUPLICATES, ""), DocumentDTO[].class);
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
    public ApiResult<Preparation> prepare(String key, boolean ocr, boolean refresh) {
        String body = JsonObject.of(Map.of("storageKey", key, "ocrRequired", ocr, "refreshText", refresh));
        return ApiResult.decode(connection.send(Operation.PREPARE_TEXT, body), Preparation.class);
    }

    @Override
    public ApiResult<AnalysisResult> analyze(String key, boolean ocr) {
        return ApiResult.decode(connection.send(Operation.ANALYZE_DOCUMENT, analysis(key, ocr)), AnalysisResult.class);
    }

    @Override
    public ApiResult<ValidationResult> validate(String key, boolean ocr) {
        return ApiResult.decode(connection.send(Operation.VALIDATE_FIELDS, analysis(key, ocr)), ValidationResult.class);
    }

    @Override
    public ApiResult<Statistics> statistics() {
        return ApiResult.decode(connection.send(Operation.GET_DOCUMENT_STATISTICS, ""), Statistics.class);
    }
}
