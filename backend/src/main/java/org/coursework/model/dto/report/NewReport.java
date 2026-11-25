package org.coursework.model.dto.report;

public record NewReport(long ownerId, String title, String sourceStorageKey, String storageKey, long sizeBytes) {
}
