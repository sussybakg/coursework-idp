package org.coursework.validator.document;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.coursework.exception.request.ValidationException;
import org.coursework.model.dto.document.DocumentMetadata;
import org.coursework.model.enums.document.DocumentFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Валидация метаданных документа")
class MetadataValidatorTest {

	private final MetadataValidator validator = new MetadataValidator();

	private static String sha256Hex(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	private static DocumentMetadata good(String filename, byte[] content) {
		return new DocumentMetadata(filename, sha256Hex(content), DocumentFormat.PDF);
	}

	@Test
	@DisplayName("Корректные метаданные проходят")
	void valid() {
		byte[] content = "hello".getBytes(StandardCharsets.UTF_8);
		assertDoesNotThrow(() -> validator.validate(good("a.pdf", content), content));
	}

	@Test
	@DisplayName("null метаданные — исключение")
	void nullMetadata() {
		byte[] content = new byte[]{1};
		assertThrows(ValidationException.class, () -> validator.validate(null, content));
	}

	@Test
	@DisplayName("Пустое содержимое — исключение")
	void emptyContent() {
		DocumentMetadata meta = new DocumentMetadata("a.pdf", "00".repeat(32), DocumentFormat.PDF);
		assertThrows(ValidationException.class, () -> validator.validate(meta, new byte[0]));
		assertThrows(ValidationException.class, () -> validator.validate(meta, null));
	}

	@Test
	@DisplayName("Пустое имя файла — исключение")
	void emptyFilename() {
		byte[] content = new byte[]{1};
		DocumentMetadata meta = new DocumentMetadata("", sha256Hex(content), DocumentFormat.PDF);
		assertThrows(ValidationException.class, () -> validator.validate(meta, content));
		DocumentMetadata blank = new DocumentMetadata("   ", sha256Hex(content), DocumentFormat.PDF);
		assertThrows(ValidationException.class, () -> validator.validate(blank, content));
	}

	@Test
	@DisplayName("null формат — исключение")
	void nullFormat() {
		byte[] content = new byte[]{1};
		DocumentMetadata meta = new DocumentMetadata("a.pdf", sha256Hex(content), null);
		assertThrows(ValidationException.class, () -> validator.validate(meta, content));
	}

	@Test
	@DisplayName("Некорректный формат SHA-256 — исключение")
	void badHashFormat() {
		byte[] content = new byte[]{1};
		DocumentMetadata meta = new DocumentMetadata("a.pdf", "not-hex", DocumentFormat.PDF);
		assertThrows(ValidationException.class, () -> validator.validate(meta, content));
	}

	@Test
	@DisplayName("Хеш не совпадает — исключение")
	void hashMismatch() {
		byte[] content = "real".getBytes(StandardCharsets.UTF_8);
		DocumentMetadata meta = new DocumentMetadata("a.pdf", sha256Hex("other".getBytes(StandardCharsets.UTF_8)), DocumentFormat.PDF);
		assertThrows(ValidationException.class, () -> validator.validate(meta, content));
	}

	@Test
	@DisplayName("Хеш в верхнем регистре принимается")
	void uppercaseHashAccepted() {
		byte[] content = "hello".getBytes(StandardCharsets.UTF_8);
		DocumentMetadata meta = new DocumentMetadata("a.pdf", sha256Hex(content).toUpperCase(), DocumentFormat.PDF);
		assertDoesNotThrow(() -> validator.validate(meta, content));
	}

	@Test
	void appliesServerLimitAtBoundary() {
		byte[] bytes = {1, 2, 3};
		assertDoesNotThrow(() -> new MetadataValidator(3).validate(good("a.pdf", bytes), bytes));
		assertThrows(ValidationException.class, () -> new MetadataValidator(2).validate(good("a.pdf", bytes), bytes));
	}
}
