package org.coursework.processing.analysis.fields;

public record ExtractedField(FieldType type, String value, String label) {
	public ExtractedField(FieldType type, String value) {
		this(type, value, "");
	}
}
