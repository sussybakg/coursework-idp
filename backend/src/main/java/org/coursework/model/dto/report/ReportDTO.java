package org.coursework.model.dto.report;

public record ReportDTO(long id, String title, String sourceStorageKey, long sizeBytes, String createdAt) {
}
