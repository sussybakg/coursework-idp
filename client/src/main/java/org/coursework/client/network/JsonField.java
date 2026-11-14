package org.coursework.client.network;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Чтение одного поля из JSON-объекта в data ответа сервера. Контракт: data ответа - всегда JSON,
 * поэтому нестрогого разбора («а вдруг это просто строка») здесь нет.
 */
public final class JsonField {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonField() {}

    /**
     * @return значение поля в виде строки (числа и логические значения - в их текстовом виде)
     * @throws IllegalArgumentException если data - не JSON-объект или в нём нет такого поля
     */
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

    /** Значение необязательного поля; пустая строка, если JSON нечитаем или поля нет. */
    public static String optional(String json, String name) {
        try {
            return required(json, name);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
