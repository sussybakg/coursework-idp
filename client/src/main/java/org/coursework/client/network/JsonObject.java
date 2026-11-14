package org.coursework.client.network;

import java.util.Map;
import java.util.StringJoiner;

/** Собирает плоский JSON-объект из строк, чисел и логических значений. Нужен, чтобы кавычки и слеши в пароле не ломали запрос. */
public final class JsonObject {
    private JsonObject() {}

    public static String of(Map<String, ?> fields) {
        StringJoiner json = new StringJoiner(",", "{", "}");
        fields.forEach((key, value) -> json.add(quote(key) + ":" + render(value)));
        return json.toString();
    }

    /** Логические значения и числа пишутся как есть, всё остальное - строкой в кавычках. */
    private static String render(Object value) {
        if (value instanceof Boolean || value instanceof Number) return value.toString();
        return quote(String.valueOf(value));
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }
}
