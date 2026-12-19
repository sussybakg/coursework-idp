package org.coursework.model.dto.document;

public record NewDocument(long ownerId, String originalFilename, long sizeBytes, String sha256, String storageKey) {
}
