package org.coursework.model.dto.document;

import java.util.List;
import org.coursework.model.entity.document.Document;
import org.coursework.processing.analysis.Classification;
import org.coursework.processing.analysis.ExtractedField;

public record DocumentAnalysis(Document document, DocumentTextDTO text, List<ExtractedField> fields, Classification classification, String summary) {
}
