package org.coursework.processing.ocr.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TextCleanerTest {
	@Test
	void removesNoiseLinesAndSoftHyphens() {
		assertEquals("Первая строка\n\nтекст\n", TextCleaner.cleanLines("Первая строка\n\n\n  | \n—\nО\nтек­ст\n"));
	}

	@Test
	void collapsesRepeatedBlankLines() {
		assertEquals("Один\n\nДва\n", TextCleaner.cleanLines("Один\n\n\n\n\nДва"));
	}

	@Test
	void stripsEdgeSeparatorsOfTableRows() {
		assertEquals("Наименование | Цена\n", TextCleaner.cleanLines("| Наименование | Цена |"));
	}

	@Test
	void emptyTextGivesEmptyResult() {
		assertEquals("", TextCleaner.cleanLines(""));
		assertEquals("", TextCleaner.cleanLines(" \n \n"));
	}
}
