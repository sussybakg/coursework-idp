package org.coursework.document.processing.analysis;

import org.coursework.document.enums.DocumentType;

public record Classification(DocumentType type, double confidence) {}