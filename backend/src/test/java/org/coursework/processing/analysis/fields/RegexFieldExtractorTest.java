package org.coursework.processing.analysis.fields;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RegexFieldExtractorTest {
	private RegexFieldExtractor extractor;

	@BeforeEach
	void setUp() {
		extractor = RegexFieldExtractor.withStandardRules();
	}

	private List<String> values(String text, FieldType type) {
		return extractor.extract(text).stream().filter(f -> f.type() == type).map(ExtractedField::value).toList();
	}

	@Test
	void numericDate() {
		assertEquals(List.of("2026-10-14"), values("Дата: 14.10.2026", FieldType.DATE));
	}

	@Test
	void verbalDate() {
		assertEquals(List.of("2026-10-14"), values("«14» октября 2026 года", FieldType.DATE));
	}

	@Test
	void dateRangeGivesBothDates() {
		List<String> dates = values("Срок выполнения 14-15.10.2026", FieldType.DATE);
		assertEquals(2, dates.size());
		assertTrue(dates.contains("2026-10-14"));
		assertTrue(dates.contains("2026-10-15"));
	}

	@Test
	void twoFullDatesWithDashStayTwoDates() {
		List<String> dates = values("с 01.01.2026-05.01.2026", FieldType.DATE);
		assertEquals(2, dates.size());
		assertTrue(dates.contains("2026-01-01"));
		assertTrue(dates.contains("2026-01-05"));
	}

	@Test
	void impossibleDateIsIgnored() {
		assertTrue(values("Дата 31.02.2026", FieldType.DATE).isEmpty());
	}

	@Test
	void amountWithSpacesAndKopecks() {
		assertEquals(List.of("12500.50"), values("Итого к оплате 12 500,50 руб.", FieldType.AMOUNT));
	}

	@Test
	void amountWithCurrencySign() {
		assertEquals(List.of("1000.00"), values("Стоимость 1000 ₽", FieldType.AMOUNT));
	}

	@Test
	void validInnIsExtracted() {
		assertEquals(List.of("7707083893"), values("ИНН 7707083893", FieldType.INN));
	}

	@Test
	void innWithWrongControlDigitIsIgnored() {
		assertTrue(values("ИНН 7707083894", FieldType.INN).isEmpty());
	}

	@Test
	void documentNumber() {
		assertEquals(List.of("25/А-3"), values("Договор № 25/А-3 от", FieldType.DOC_NUMBER));
	}

	@Test
	void labelIsTakenFromTheSameLine() {
		ExtractedField field = extractor.extract("Дата подписания: 14.10.2026").get(0);
		assertEquals("Дата подписания", field.label());
	}

	@Test
	void textWithoutFieldsGivesEmptyResult() {
		assertTrue(extractor.extract("Обычный текст без данных").isEmpty());
	}
}
