package org.coursework.client.report;

public record ReportInfo(long id, String title, String sourceFilename, String createdAt,
                         String status, String extension) {
    public String filename() { return "report-" + id + "." + extension; }
}
