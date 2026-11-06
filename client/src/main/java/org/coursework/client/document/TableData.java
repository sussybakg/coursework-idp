package org.coursework.client.document;

import java.util.List;

/** Готовая к показу таблица: заголовки и строки текста. Ничего не знает о JavaFX. */
public record TableData(List<String> columns, List<List<String>> rows) {

    public static TableData empty(String column) {
        return new TableData(List.of(column), List.of());
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }
}
