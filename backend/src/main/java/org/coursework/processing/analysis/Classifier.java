package org.coursework.processing.analysis;

import java.util.List;

public interface Classifier {
	Classification classify(String text, List<ExtractedField> fields);
}
