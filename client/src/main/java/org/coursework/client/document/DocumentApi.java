package org.coursework.client.document;

import java.nio.file.Path;
import java.util.List;

import org.coursework.client.user.OperationResult;

public interface DocumentApi {
    OperationResult upload(Path file);

    List<DocumentInfo> list();
    default Path localPath(String storageKey) { return null; }
    DownloadResult download(String storageKey);

    OperationResult delete(String storageKey);

    OperationResult classify(String storageKey, boolean ocr);

    OperationResult extractValues(String storageKey, boolean ocr);

    OperationResult extractText(String storageKey, boolean ocr);

    OperationResult summarize(String storageKey, boolean ocr, int maxSentences);

    OperationResult findDuplicates();

    OperationResult startOcr(String storageKey);

    StatusResult status(String storageKey);

    OperationResult createReport(String storageKey, boolean ocr);

    OperationResult listReports();
    OperationResult deleteReport(long reportId);

    DownloadResult exportReport(long reportId);
}
