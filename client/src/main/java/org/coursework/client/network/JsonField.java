package org.coursework.client.network;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class JsonField {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonField() {}

    public static String required(String json, String name) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Сервер не прислал данные");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (Exception e) {
            throw new IllegalArgumentException("Ответ сервера не является корректным JSON", e);
        }
        JsonNode value = root.path(name);
        if (!root.isObject() || value.isMissingNode() || value.isNull()) {
            throw new IllegalArgumentException("В ответе сервера нет поля «" + name + "»");
        }
        return value.asString("");
    }

    public static java.util.Set<String> strings(String json, String name) {
        java.util.Set<String> result = new java.util.LinkedHashSet<>();
        try {
            for (JsonNode item : MAPPER.readTree(json).path(name)) {
                result.add(item.asString(""));
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static String optional(String json, String name) {
        try {
            return required(json, name);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
