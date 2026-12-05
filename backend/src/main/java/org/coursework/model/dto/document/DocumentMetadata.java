package org.coursework.model.dto.document;

import org.coursework.model.enums.document.DocumentFormat;

public record DocumentMetadata(String filename, String sha256, DocumentFormat format) {
}
