package org.coursework.client.report;

public record ReportInfo(long id, String title, String sourceStorageKey, String createdAt,
                         String status, String extension) {
    public String filename() { return "report-" + id + "." + extension; }
}
