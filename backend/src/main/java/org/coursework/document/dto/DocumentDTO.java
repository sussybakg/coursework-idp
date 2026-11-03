package org.coursework.document.dto;

import org.coursework.document.enums.DocumentFormat;

public record DocumentDTO(
        String originalFilename,
        DocumentFormat format,
        long sizeBytes,
        String sha256,
        String storageKey
) {
}
