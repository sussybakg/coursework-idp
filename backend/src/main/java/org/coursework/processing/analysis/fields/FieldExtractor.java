package org.coursework.processing.analysis.fields;

import java.util.List;

public interface FieldExtractor {
	List<ExtractedField> extract(String text);
}
