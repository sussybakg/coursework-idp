package org.coursework.client.document;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * Разбор JSON, который присылает сервер. Имена полей собраны здесь, в одном месте:
 * если на сервере они называются иначе, правится только этот класс.
 */
final class DocumentJson {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private DocumentJson() {}

    /** Ответ GET_DOCUMENT_LIST: массив объектов или объект, внутри которого есть массив. */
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
                    text(item, "status"),
                    text(item, "docType", "type")));
        }
        if (result.isEmpty() && array.size() > 0) {
            throw new IllegalArgumentException("В списке документов нет поля storageKey: проверьте формат ответа сервера");
        }
        return result;
    }

    /** Контрольная сумма из метаданных скачанного документа; пустая строка, если её там нет. */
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
