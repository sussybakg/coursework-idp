package org.coursework.client.document;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Превращает поле data из ответа сервера в таблицу. Формат ответа заранее не известен, поэтому понимает несколько:
 * массив объектов, объект с массивом внутри, объект «поле: значение» (значения могут быть списками),
 * массив строк, а также обычный текст со строками вида «ПОЛЕ: значение».
 */
public final class TableParser {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Порядок столбцов для известных полей: сначала понятное человеку, технические (хеш, ключ) в конце. */
    private static final List<String> ORDER = List.of("id", "originalFilename", "filename", "name", "field",
            "type", "fieldType", "docType", "format", "value", "status", "confidence", "sizeBytes",
            "uploadedAt", "sha256", "storageKey");

    /** «ПОЛЕ: значение»: двоеточие или «=» с пробелом после, слева простое название без скобок и кавычек. */
    private static final Pattern KEY_VALUE = Pattern.compile("^([^:=\\[\\]{}\"]{1,60}?)\\s*[:=]\\s+(\\S.*)$");

    private TableParser() {}

    /** @param valueColumnTitle заголовок столбца, если в ответе только список значений («Тип документа», «Ключ документа») */
    public static TableData parse(String data, String valueColumnTitle) {
        if (data == null || data.isBlank()) return TableData.empty(valueColumnTitle);
        String text = data.trim();
        if (text.startsWith("{") || text.startsWith("[") || text.startsWith("\"")) {
            JsonNode root = tryRead(text);
            if (root != null) return fromJson(root, valueColumnTitle);
        }
        return fromText(text, valueColumnTitle);
    }

    // ---------- JSON ----------

    private static TableData fromJson(JsonNode root, String title) {
        if (root.isArray()) return fromArray(root, title);
        if (root.isObject()) {
            JsonNode array = firstObjectArray(root);
            return array != null ? fromArray(array, title) : fromObject(root);
        }
        return new TableData(List.of(title), List.of(List.of(Labels.value(cell(root)))));
    }

    private static TableData fromArray(JsonNode array, String title) {
        boolean hasObjects = false;
        for (JsonNode item : array) {
            if (item.isObject()) { hasObjects = true; break; }
        }
        if (!hasObjects) {
            List<List<String>> rows = new ArrayList<>();
            for (JsonNode item : array) rows.add(List.of(Labels.value(cell(item))));
            return new TableData(List.of(title), rows);
        }

        Set<String> keys = new LinkedHashSet<>();
        for (JsonNode item : array) {
            if (!item.isObject()) continue;
            for (Map.Entry<String, JsonNode> e : item.properties()) keys.add(e.getKey());
        }
        List<String> columns = sortedKeys(keys);

        List<List<String>> rows = new ArrayList<>();
        for (JsonNode item : array) {
            List<String> row = new ArrayList<>();
            if (item.isObject()) {
                for (String key : columns) row.add(Labels.value(cell(item.path(key))));
            } else {
                row.add(Labels.value(cell(item)));               // посторонний элемент не теряем
                while (row.size() < columns.size()) row.add("");
            }
            rows.add(row);
        }
        return new TableData(columns.stream().map(Labels::header).toList(), rows);
    }

    /** Объект «поле: значение»; если значение список (например, все даты документа), на каждый элемент своя строка. */
    private static TableData fromObject(JsonNode object) {
        List<List<String>> rows = new ArrayList<>();
        for (Map.Entry<String, JsonNode> e : object.properties()) {
            String field = Labels.value(Labels.header(e.getKey()));
            JsonNode value = e.getValue();
            if (value.isArray() && value.size() > 0) {
                for (JsonNode item : value) rows.add(List.of(field, Labels.value(cell(item))));
            } else if (!value.isArray()) {
                rows.add(List.of(field, Labels.value(cell(value))));
            }
        }
        return new TableData(List.of("Поле", "Значение"), rows);
    }

    private static JsonNode firstObjectArray(JsonNode object) {
        for (Map.Entry<String, JsonNode> e : object.properties()) {
            JsonNode value = e.getValue();
            if (!value.isArray()) continue;
            for (JsonNode item : value) {
                if (item.isObject()) return value;
            }
        }
        return null;
    }

    private static List<String> sortedKeys(Set<String> keys) {
        List<String> sorted = new ArrayList<>();
        for (String known : ORDER) if (keys.contains(known)) sorted.add(known);
        for (String key : keys) if (!sorted.contains(key)) sorted.add(key);     // неизвестные — в порядке появления
        return sorted;
    }

    private static String cell(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return "";
        if (node.isContainer()) return node.toString();      // вложенное показываем как короткий JSON
        return node.asString();
    }

    private static JsonNode tryRead(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            return null;                                         // не JSON — разберём как обычный текст
        }
    }

    // ---------- обычный текст ----------

    private static TableData fromText(String text, String title) {
        List<String> lines = text.lines().map(String::strip).filter(l -> !l.isEmpty()).toList();

        List<List<String>> pairs = new ArrayList<>();
        for (String line : lines) {
            Matcher m = KEY_VALUE.matcher(line);
            if (!m.matches()) { pairs = null; break; }
            pairs.add(List.of(Labels.value(m.group(1).strip()), Labels.value(m.group(2).strip())));
        }
        if (pairs != null) return new TableData(List.of("Поле", "Значение"), pairs);

        List<List<String>> rows = new ArrayList<>();
        for (String line : lines) rows.add(List.of(Labels.value(line)));
        return new TableData(List.of(title), rows);
    }
}
