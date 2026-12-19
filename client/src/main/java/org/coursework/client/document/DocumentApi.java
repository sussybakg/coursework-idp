package org.coursework.client.document;

import org.coursework.client.network.ApiResult;
import org.coursework.network.protocol.DocumentResults.*;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.ExtractedField;
import org.coursework.model.dto.document.DocumentDTO;

import java.nio.file.Path;
import java.util.List;

import org.coursework.client.network.DownloadResult;
import org.coursework.client.user.OperationResult;

public interface DocumentApi {
    ApiResult<Preparation> prepare(String key, boolean ocr, boolean refresh);
    ApiResult<AnalysisResult> analyze(String key, boolean ocr);
    ApiResult<ValidationResult> validate(String key, boolean ocr);
    ApiResult<Statistics> statistics();

    OperationResult upload(Path file);

    List<DocumentInfo> list();
    DownloadResult download(String storageKey);

    OperationResult delete(String storageKey);

    ApiResult<Classification> classify(String storageKey, boolean ocr);

    ApiResult<ExtractedField[]> extractValues(String storageKey, boolean ocr);

    default OperationResult extractText(String storageKey, boolean ocr) {
        return extractText(storageKey, ocr, false);
    }

    OperationResult extractText(String storageKey, boolean ocr, boolean refreshText);

    OperationResult summarize(String storageKey, boolean ocr);

    OperationResult summarize(String storageKey, boolean ocr, int maxSentences);

    ApiResult<DocumentDTO[]> findDuplicates();


    StatusResult status(String storageKey);
}
