package org.coursework.model.dto.document;

import org.coursework.model.enums.document.DocumentFormat;

public record DocumentDTO(String originalFilename, DocumentFormat format, long sizeBytes, String sha256, String storageKey) {
}
