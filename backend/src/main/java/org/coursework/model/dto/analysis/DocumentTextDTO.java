package org.coursework.model.dto.analysis;

import org.coursework.model.enums.document.TextSource;

public record DocumentTextDTO(String text, TextSource source) {
}
