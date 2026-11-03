package org.coursework.document.dto;

import org.coursework.document.entity.Document;

public record DocumentContent(Document document, byte[] content) {
}
