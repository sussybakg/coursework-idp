package org.coursework.processing.ocr.recognizer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.coursework.exception.document.OcrException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CTC-декодирование (greedy + collapse + blank)")
class CtcDecoderTest {

	private static final List<String> ALPHABET = List.of("", "a", "b", "c", " ");

	private static float[] step(int bestIndex) {
		float[] row = new float[ALPHABET.size()];
		for (int i = 0; i < row.length; i++) {
			row[i] = (i == bestIndex) ? 0.9f : 0.1f / (row.length - 1);
		}
		return row;
	}

	private static float[][] steps(int... bestIndices) {
		float[][] result = new float[bestIndices.length][];
		for (int i = 0; i < bestIndices.length; i++) {
			result[i] = step(bestIndices[i]);
		}
		return result;
	}

	@Test
	@DisplayName("Все blank — пустой текст и score 0")
	void allBlank() {
		CtcDecoder.Result result = new CtcDecoder(ALPHABET).decode(steps(0, 0, 0, 0));
		assertEquals("", result.text());
		assertEquals(0f, result.score());
	}

	@Test
	@DisplayName("Повторяющиеся символы схлопываются")
	void repeatedSymbolsCollapse() {
		CtcDecoder.Result result = new CtcDecoder(ALPHABET).decode(steps(1, 1, 1, 0, 1));
		assertEquals("aa", result.text());
	}

	@Test
	@DisplayName("Blank разделяет одинаковые символы")
	void blankSeparatesSameSymbols() {
		CtcDecoder.Result result = new CtcDecoder(ALPHABET).decode(steps(1, 0, 1));
		assertEquals("aa", result.text());
	}

	@Test
	@DisplayName("Разные символы идут подряд")
	void differentSymbols() {
		CtcDecoder.Result result = new CtcDecoder(ALPHABET).decode(steps(1, 2, 3));
		assertEquals("abc", result.text());
	}

	@Test
	@DisplayName("Пробел в конце алфавита декодируется")
	void spaceDecoded() {
		CtcDecoder.Result result = new CtcDecoder(ALPHABET).decode(steps(1, 4, 2));
		assertEquals("a b", result.text());
	}

	@Test
	@DisplayName("Score — среднее по уверенным символам")
	void averageScore() {
		CtcDecoder.Result result = new CtcDecoder(ALPHABET).decode(steps(1, 2, 3));
		assertEquals(0.9f, result.score(), 0.0001f);
	}

	@Test
	@DisplayName("Несовпадение словаря и модели — OcrException")
	void alphabetMismatch() {
		CtcDecoder decoder = new CtcDecoder(List.of("", "a"));
		assertThrows(OcrException.class, () -> decoder.decode(steps(1, 2, 3)));
	}
}
