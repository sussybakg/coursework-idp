package org.coursework.model.dto.analysis;

import java.util.List;
import org.coursework.model.entity.document.Document;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.ExtractedField;

public record DocumentAnalysis(Document document, DocumentTextDTO text, List<ExtractedField> fields, Classification classification, String summary) {
}
