package org.coursework.processing.analysis.classification;

import org.coursework.model.enums.document.DocumentType;

public record Classification(DocumentType type, double confidence) {
}
