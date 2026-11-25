package org.coursework.client.document;

import java.util.Map;

/** Русские подписи для заголовков и значений, которые приходят с сервера в виде кодов. */
public final class Labels {
    private Labels() {}

    private static final Map<String, String> HEADERS = Map.ofEntries(
            Map.entry("id", "№"),
            Map.entry("storageKey", "Ключ"),
            Map.entry("originalFilename", "Файл"),
            Map.entry("filename", "Файл"),
            Map.entry("name", "Название"),
            Map.entry("field", "Поле"),
            Map.entry("type", "Тип"),
            Map.entry("fieldType", "Тип поля"),
            Map.entry("docType", "Тип документа"),
            Map.entry("format", "Формат"),
            Map.entry("status", "Статус"),
            Map.entry("value", "Значение"),
            Map.entry("confidence", "Уверенность"),
            Map.entry("sizeBytes", "Размер, байт"),
            Map.entry("uploadedAt", "Загружен"),
            Map.entry("title", "Название"),
            Map.entry("createdAt", "Создан"),
            Map.entry("sourceStorageKey", "Ключ документа"),
            Map.entry("sha256", "SHA-256"));

    private static final Map<String, String> VALUES = Map.ofEntries(
            Map.entry("DATE", "Дата"),
            Map.entry("AMOUNT", "Сумма"),
            Map.entry("INN", "ИНН"),
            Map.entry("DOC_NUMBER", "Номер документа"),
            Map.entry("CONTRACT", "Договор"),
            Map.entry("INVOICE", "Счёт"),
            Map.entry("ACT", "Акт"),
            Map.entry("WAYBILL", "Накладная"),
            Map.entry("UNKNOWN", "Не определён"),
            Map.entry("UPLOADED", "Загружен"),
            Map.entry("PROCESSING", "Обрабатывается"),
            Map.entry("PROCESSED", "Обработан"),
            Map.entry("FAILED", "Ошибка"));

    /** Заголовок столбца по имени поля; неизвестные имена остаются как есть. */
    public static String header(String key) {
        return HEADERS.getOrDefault(key, key);
    }

    /** Значение для показа: код типа или статуса превращается в слово, всё остальное не меняется. */
    public static String value(String text) {
        return VALUES.getOrDefault(text, text);
    }
}
