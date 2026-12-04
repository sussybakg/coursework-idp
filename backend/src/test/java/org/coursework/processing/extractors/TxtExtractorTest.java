package org.coursework.processing.extractors;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Чтение TXT с разными кодировками")
class TxtExtractorTest {

	private final TxtExtractor utf8 = new TxtExtractor(StandardCharsets.UTF_8);

	@Test
	@DisplayName("Пустой массив — пустая строка")
	void emptyContent() {
		assertEquals("", utf8.extract(new byte[0]));
	}

	@Test
	@DisplayName("UTF-8: русский текст")
	void utf8Russian() {
		byte[] bytes = "Привет, мир!".getBytes(StandardCharsets.UTF_8);
		assertEquals("Привет, мир!", utf8.extract(bytes));
	}

	@Test
	@DisplayName("UTF-8: латиница и цифры")
	void utf8LatinDigits() {
		byte[] bytes = "Hello 123".getBytes(StandardCharsets.UTF_8);
		assertEquals("Hello 123", utf8.extract(bytes));
	}

	@Test
	@DisplayName("BOM в начале не ломает чтение")
	void bomPreserved() {
		byte[] body = "text".getBytes(StandardCharsets.UTF_8);
		byte[] withBom = new byte[body.length + 3];
		withBom[0] = (byte) 0xEF;
		withBom[1] = (byte) 0xBB;
		withBom[2] = (byte) 0xBF;
		System.arraycopy(body, 0, withBom, 3, body.length);
		assertEquals("\uFEFFtext", utf8.extract(withBom));
	}

	@Test
	@DisplayName("Пробелы сохраняются")
	void whitespaceOnly() {
		byte[] bytes = "   ".getBytes(StandardCharsets.UTF_8);
		assertEquals("   ", utf8.extract(bytes));
	}
}
