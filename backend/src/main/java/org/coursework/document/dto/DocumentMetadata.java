package org.coursework.document.dto;

import org.coursework.document.enums.DocumentFormat;

public record DocumentMetadata(String filename, String sha256, DocumentFormat format) { }
