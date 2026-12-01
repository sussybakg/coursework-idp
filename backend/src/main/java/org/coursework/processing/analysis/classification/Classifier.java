package org.coursework.processing.analysis.classification;

import java.util.List;
import org.coursework.processing.analysis.fields.ExtractedField;

public interface Classifier {
	Classification classify(String text, List<ExtractedField> fields);
}
