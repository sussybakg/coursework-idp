package org.coursework.client.document;

public record ReportInfo(long id, String title, String sourceStorageKey, String createdAt,
                         String status, String extension) {
    public String filename() { return "report-" + id + "." + extension; }
}
