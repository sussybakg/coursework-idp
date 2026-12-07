package org.coursework.client.document;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

final class DocumentJson {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private DocumentJson() {}

    static List<DocumentInfo> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        JsonNode root = read(json);
        JsonNode array = root.isArray() ? root : firstArrayField(root);
        if (array == null) throw new IllegalArgumentException("Неожиданный формат списка документов");

        List<DocumentInfo> result = new ArrayList<>();
        for (JsonNode item : array) {
            String key = text(item, "storageKey", "storage_key");
            if (key.isEmpty()) continue;
            result.add(new DocumentInfo(key,
                    text(item, "originalFilename", "filename", "name"),
                    text(item, "format"),
                    item.path("sizeBytes").asLong(0),
                    text(item, "sha256"), text(item, "status"), text(item, "uploadedAt"), text(item, "documentType")));
        }
        if (result.isEmpty() && array.size() > 0) {
            throw new IllegalArgumentException("В списке документов нет поля storageKey: проверьте формат ответа сервера");
        }
        return result;
    }

    static List<ReportInfo> parseReports(String json) {
        JsonNode tree = MAPPER.readTree(json);
        if (!tree.isArray()) throw new IllegalArgumentException("Список отчётов имеет неверный формат.");

        List<ReportInfo> reports = new ArrayList<>();
        for (JsonNode node : tree) {
            String extension = node.path("extension").asString("").equals("txt") ? "txt" : "pdf";
            reports.add(new ReportInfo(node.path("id").asLong(), node.path("title").asString("Отчёт"),
                    node.path("sourceStorageKey").asString(""), node.path("createdAt").asString(""),
                    node.path("status").asString("READY"), extension));
        }
        return reports;
    }

    static String sha256(String metadataJson) {
        if (metadataJson == null || metadataJson.isBlank()) return "";
        try {
            return text(read(metadataJson), "sha256");
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private static JsonNode read(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new IllegalArgumentException("Ответ сервера не является корректным JSON", e);
        }
    }

    private static JsonNode firstArrayField(JsonNode object) {
        for (JsonNode value : object) {
            if (value.isArray()) return value;
        }
        return null;
    }

    private static String text(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode value = node.path(name);
            if (!value.isMissingNode() && !value.isNull()) return value.asString("");
        }
        return "";
    }
}
