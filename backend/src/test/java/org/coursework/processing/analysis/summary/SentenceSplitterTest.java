package org.coursework.processing.analysis.summary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SentenceSplitterTest {
	@Test
	void splitsByPeriodBeforeCapitalLetter() {
		assertEquals(List.of("Первое предложение.", "Второе предложение."), SentenceSplitter.split("Первое предложение. Второе предложение."));
	}

	@Test
	void doesNotSplitAfterAbbreviation() {
		List<String> sentences = SentenceSplitter.split("Офис находится на ул. Ленина в центре города.");
		assertEquals(1, sentences.size());
	}

	@Test
	void doesNotSplitAfterListNumberAndRemovesIt() {
		List<String> sentences = SentenceSplitter.split("3.1. Общие требования к системе описаны ниже.");
		assertEquals(List.of("Общие требования к системе описаны ниже."), sentences);
	}

	@Test
	void joinsLinesOfOneParagraphAndHyphenatedWords() {
		List<String> sentences = SentenceSplitter.split("Поставщик обязуется передать товар в собст-\nвенность покупателя полностью.");
		assertEquals(List.of("Поставщик обязуется передать товар в собственность покупателя полностью."), sentences);
	}

	@Test
	void skipsTableRows() {
		List<String> sentences = SentenceSplitter.split("Номер\tНазвание\tСрок\nПолноценное предложение остается в тексте.");
		assertEquals(List.of("Полноценное предложение остается в тексте."), sentences);
	}

	@Test
	void splitsVeryLongSentenceByClauses() {
		String clause = "первая часть длинного перечня требований к системе";
		String text = ("Требования: " + clause + "; ").repeat(12).trim();
		assertTrue(SentenceSplitter.split(text).size() > 1);
	}

	@Test
	void emptyTextGivesNoSentences() {
		assertTrue(SentenceSplitter.split("  \n\n ").isEmpty());
	}
}
