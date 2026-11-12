package org.coursework.model.dto.document;

import org.coursework.model.entity.document.Document;

public record DocumentContent(Document document, byte[] content) {
}
