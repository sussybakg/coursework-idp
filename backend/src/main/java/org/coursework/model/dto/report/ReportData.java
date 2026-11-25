package org.coursework.model.dto.report;

import java.util.List;

/** Всё, что попадает в PDF, уже в виде готовых строк: рендереру не нужно знать про сущности и enum-ы. */
public record ReportData(String title, String generatedAt, String author, List<Property> properties, String classification, String summary,
    List<FieldRow> fields, String textSource, String text, boolean textTruncated) {

	public record Property(String name, String value) {
	}

	public record FieldRow(String type, String value, String label) {
	}
}
