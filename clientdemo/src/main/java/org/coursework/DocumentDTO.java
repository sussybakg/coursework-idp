package org.coursework;

public record DocumentDTO(
        String originalFilename,
        DocumentFormat format,
        long sizeBytes,
        String sha256,
        String storageKey
) {
}
