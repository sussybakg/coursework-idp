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
        var dtos = MAPPER.readValue(json, org.coursework.model.dto.document.DocumentDTO[].class);
        List<DocumentInfo> result = new ArrayList<>();
        for (var item : dtos) {
            result.add(new DocumentInfo(item.storageKey(), item.originalFilename(), item.format().name(), item.sizeBytes(),
                    item.sha256(), item.status().name(), item.uploadedAt(), item.documentType()));
        }
        return result;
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

    private static String text(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode value = node.path(name);
            if (!value.isMissingNode() && !value.isNull()) return value.asString("");
        }
        return "";
    }
}
