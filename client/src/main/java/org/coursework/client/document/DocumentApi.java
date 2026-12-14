package org.coursework.client.document;

import java.nio.file.Path;
import java.util.List;

import org.coursework.client.network.DownloadResult;
import org.coursework.client.user.OperationResult;

public interface DocumentApi {
    OperationResult prepare(String key, boolean ocr, boolean refresh);
    OperationResult analyze(String key, boolean ocr);
    OperationResult validate(String key, boolean ocr);
    OperationResult statistics();

    OperationResult upload(Path file);

    List<DocumentInfo> list();
    default Path localPath(String storageKey) { return null; }
    DownloadResult download(String storageKey);

    OperationResult delete(String storageKey);

    OperationResult classify(String storageKey, boolean ocr);

    OperationResult extractValues(String storageKey, boolean ocr);

    default OperationResult extractText(String storageKey, boolean ocr) {
        return extractText(storageKey, ocr, false);
    }

    OperationResult extractText(String storageKey, boolean ocr, boolean refreshText);

    OperationResult summarize(String storageKey, boolean ocr);

    OperationResult summarize(String storageKey, boolean ocr, int maxSentences);

    OperationResult findDuplicates();

    OperationResult startOcr(String storageKey);

    StatusResult status(String storageKey);
}
