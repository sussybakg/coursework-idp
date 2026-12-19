package org.coursework.client.table;

import java.util.Map;

public final class Labels {
    private Labels() {}

    private static final Map<String, String> HEADERS = Map.ofEntries(
            Map.entry("id", "№"),
            Map.entry("storageKey", "Ключ"),
            Map.entry("originalFilename", "Файл"),
            Map.entry("filename", "Файл"),
            Map.entry("name", "Название"),
            Map.entry("field", "Поле"),
            Map.entry("label", "Название"),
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
            Map.entry("sourceFilename", "Имя документа"),
            Map.entry("sha256", "SHA-256"));

    private static final Map<String, String> VALUES = Map.ofEntries(
            Map.entry("DATE", "Дата"),
            Map.entry("AMOUNT", "Сумма"),
            Map.entry("INN", "ИНН"),
            Map.entry("INN_UNVERIFIED", "ИНН (проверьте)"),
            Map.entry("UNP", "УНП"),
            Map.entry("UNP_UNVERIFIED", "УНП (проверьте)"),
            Map.entry("KPP", "КПП"),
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

    public static String header(String key) {
        return HEADERS.getOrDefault(key, key);
    }

    public static String value(String text) {
        return VALUES.getOrDefault(text, text);
    }
}
