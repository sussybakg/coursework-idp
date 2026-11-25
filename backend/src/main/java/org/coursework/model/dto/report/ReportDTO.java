package org.coursework.model.dto.report;

/** createdAt — ISO-8601 строкой, чтобы формат JSON не зависел от настроек Jackson. */
public record ReportDTO(long id, String title, String sourceStorageKey, long sizeBytes, String createdAt) {
}
