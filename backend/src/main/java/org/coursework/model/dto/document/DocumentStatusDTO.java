package org.coursework.model.dto.document;

import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;

public record DocumentStatusDTO(DocumentStatus status, TextSource textSource) {
}
