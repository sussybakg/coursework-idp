package org.coursework.model.enums.document;

public enum DocumentType {
	CONTRACT("Договор"), INVOICE("Счёт"), ACT("Акт"), WAYBILL("Накладная"), UNKNOWN("Не определён");

	private final String title;

	DocumentType(String title) {
		this.title = title;
	}

	public String title() {
		return title;
	}
}
