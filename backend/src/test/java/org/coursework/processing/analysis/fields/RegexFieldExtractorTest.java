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
	void innWithWrongControlDigitIsMarkedForReview() {
		assertTrue(values("ИНН 7707083894", FieldType.INN).isEmpty());
		assertEquals(List.of("7707083894"), values("ИНН 7707083894", FieldType.INN_UNVERIFIED));
	}

	@Test
	void extractsInnAndKppFromOcrText() {
		String text = "ООО «Орион», ИНН 7722345967, КПП 772401001, 115404";
		assertEquals(List.of("7722345967"), values(text, FieldType.INN_UNVERIFIED));
		assertEquals(List.of("772401001"), values(text, FieldType.KPP));
	}

	@Test
	void kppDoesNotMatchThePrefixOfALongerNumber() {
		assertTrue(values("КПП 7724010012", FieldType.KPP).isEmpty());
	}

	@Test
	void kppAllowsLatinLettersInReasonCode() {
		assertEquals(List.of("7724AB001"), values("кпп: 7724ab001", FieldType.KPP));
	}

	@Test
	void extractsUnpWithValidControlDigit() {
		assertEquals(List.of("200988541"), values("унп: 200988541", FieldType.UNP));
		assertTrue(values("УНП 200988541", FieldType.INN).isEmpty());
	}

	@Test
	void marksUnpWithWrongControlDigit() {
		assertEquals(List.of("200988542"), values("УНП № 200988542", FieldType.UNP_UNVERIFIED));
		assertTrue(values("УНП 200988542", FieldType.UNP).isEmpty());
	}

	@Test
	void doesNotExtractPrefixOfLongOrMalformedUnp() {
		for (String text : List.of("УНП 2009885410", "УНП 200988541A", "УНПФ 200988541")) {
			assertTrue(values(text, FieldType.UNP).isEmpty());
			assertTrue(values(text, FieldType.UNP_UNVERIFIED).isEmpty());
		}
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
