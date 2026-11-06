package org.coursework.document.processing.analysis;

import java.util.List;

public interface FieldExtractor {
    List<ExtractedField> extract(String text);
}
