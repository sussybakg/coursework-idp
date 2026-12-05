package org.coursework.client.table;

import java.util.List;

public record TableData(List<String> columns, List<List<String>> rows) {
    public static TableData empty(String column) {
        return new TableData(List.of(column), List.of());
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }
}
