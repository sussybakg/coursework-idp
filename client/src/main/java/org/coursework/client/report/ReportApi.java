package org.coursework.client.report;

import java.util.List;
import org.coursework.client.network.DownloadResult;
import org.coursework.client.user.OperationResult;

public interface ReportApi {
    OperationResult createReport(String storageKey, boolean ocr);

    List<ReportInfo> listReports();

    OperationResult deleteReport(long reportId);

    DownloadResult exportReport(long reportId);
}
