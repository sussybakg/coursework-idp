package org.coursework.model.dto.report;

public record ReportDTO(long id, String title, String sourceFilename, long sizeBytes, String createdAt) {
}
