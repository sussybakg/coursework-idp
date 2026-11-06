package org.coursework.client.document;

import java.util.ArrayList;
import java.util.List;

/** Строка списка документов. storageKey нужен для всех операций с документом, пользователю его не показываем. */
public record DocumentInfo(String storageKey, String filename, String format, String status, String docType) {

    @Override
    public String toString() {
        List<String> parts = new ArrayList<>();
        parts.add(filename.isEmpty() ? storageKey : filename);
        if (!format.isEmpty()) parts.add(format);
        if (!docType.isEmpty()) parts.add(docType);
        if (!status.isEmpty()) parts.add(status);
        return String.join("  ·  ", parts);
    }
}
