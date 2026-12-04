package org.coursework.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class TextWrapperTest {
	private static double width(String s) {
		return s.length();
	}

	@Test
	void wrapsByWords() {
		assertEquals(List.of("aaa bbb", "ccc"), TextWrapper.wrap("aaa bbb ccc", 8, TextWrapperTest::width));
	}

	@Test
	void shortTextStaysInOneLine() {
		assertEquals(List.of("abc def"), TextWrapper.wrap("abc def", 20, TextWrapperTest::width));
	}

	@Test
	void splitsWordLongerThanLine() {
		List<String> lines = TextWrapper.wrap("abcdefghijkl", 5, TextWrapperTest::width);
		assertEquals(List.of("abcde", "fghij", "kl"), lines);
	}

	@Test
	void everyLineFitsIntoTheLimit() {
		List<String> lines = TextWrapper.wrap("отчёт_по_документу_с_очень_длинным_названием_файла.pdf и ещё слова", 12, TextWrapperTest::width);
		assertTrue(lines.stream().allMatch(l -> l.length() <= 12));
	}

	@Test
	void blankTextGivesOneEmptyLine() {
		assertEquals(List.of(""), TextWrapper.wrap("   ", 10, TextWrapperTest::width));
	}
}
