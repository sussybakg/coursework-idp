package org.coursework.processing.analysis.summary;

import java.util.List;
import org.coursework.processing.analysis.fields.ExtractedField;

public interface Summarizer {
	String summarize(String text, List<ExtractedField> fields, int maxSentences);
}
