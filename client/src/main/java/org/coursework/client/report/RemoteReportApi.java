package org.coursework.client.report;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.coursework.client.network.DownloadResult;
import org.coursework.client.network.Connection;
import org.coursework.client.network.JsonObject;
import org.coursework.client.user.OperationResult;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class RemoteReportApi implements ReportApi {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final Connection connection;

    public RemoteReportApi(Connection connection) {
        this.connection = connection;
    }

    @Override
    public OperationResult createReport(String storageKey, boolean ocr) {
        String body = JsonObject.of(Map.of("storageKey", storageKey, "ocrRequired", ocr));
        return OperationResult.from(connection.send(Operation.CREATE_REPORT, body)).unwrap("id");
    }

    @Override
    public List<ReportInfo> listReports() {
        Response response = connection.send(Operation.GET_REPORT_LIST, "");
        if (!response.success()) throw new IllegalStateException(response.message());
        return parseReports(response.data());
    }

    @Override
    public OperationResult deleteReport(long reportId) {
        return OperationResult.from(connection.send(Operation.DELETE_REPORT, JsonObject.of(Map.of("id", reportId))));
    }

    @Override
    public DownloadResult exportReport(long reportId) {
        Response response = connection.send(Operation.DOWNLOAD_REPORT, JsonObject.of(Map.of("id", reportId)));
        if (!response.success()) return DownloadResult.failure(response.message());
        byte[] content = response.payload();
        if (content == null || content.length == 0) return DownloadResult.failure("Сервер не передал файл отчёта");
        return new DownloadResult(true, response.message(), response.data(), content);
    }

    private static List<ReportInfo> parseReports(String json) {
        JsonNode tree = MAPPER.readTree(json);
        if (!tree.isArray()) throw new IllegalArgumentException("Список отчётов имеет неверный формат.");

        List<ReportInfo> reports = new ArrayList<>();
        for (JsonNode node : tree) {
            String extension = node.path("extension").asString("").equals("txt") ? "txt" : "pdf";
            reports.add(new ReportInfo(node.path("id").asLong(), node.path("title").asString("Отчёт"),
                    node.path("sourceFilename").asString(""), node.path("createdAt").asString(""),
                    node.path("status").asString("READY"), extension));
        }
        return reports;
    }
}
