package org.coursework.model.dto.report;

public record NewReport(long ownerId, String sourceFilename, String storageKey, long sizeBytes) {
}
