package org.coursework.model.dto.document;

import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;

public record DocumentDTO(String originalFilename, DocumentFormat format, long sizeBytes, String sha256, String storageKey, DocumentStatus status,
    String uploadedAt, String documentType) {
}
