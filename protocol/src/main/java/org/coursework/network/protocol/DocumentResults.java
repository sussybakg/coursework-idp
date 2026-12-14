package org.coursework.network.protocol;

import java.util.List;
import java.util.Map;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.ExtractedField;

public final class DocumentResults {
    private DocumentResults() {}

    public enum Preparation { READY, WAIT }

    public record Statistics(int total, Map<String, Integer> byType, Map<String, Integer> byStatus) {}

    public record AnalysisResult(String text, Classification classification, List<ExtractedField> fields, String summary) {}

    public record ValidationResult(int fieldCount, List<String> issues) {}
}
