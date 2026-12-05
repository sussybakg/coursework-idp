package org.coursework.processing.extractors;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.coursework.exception.ServerException;
import org.coursework.model.enums.document.DocumentFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Выбор экстрактора по формату")
class TextExtractorRegistryTest {

	private final TextExtractorRegistry registry = new TextExtractorRegistry(StandardCharsets.UTF_8);

	@Test
	@DisplayName("Для PDF/DOCX/TXT возвращается экстрактор")
	void knownFormats() {
		assertNotNull(registry.forFormat(DocumentFormat.PDF));
		assertNotNull(registry.forFormat(DocumentFormat.DOCX));
		assertNotNull(registry.forFormat(DocumentFormat.TXT));
	}

	@Test
	@DisplayName("TXT-экстрактор — TxtExtractor")
	void txtIsTxtExtractor() {
		assertTrue(registry.forFormat(DocumentFormat.TXT) instanceof TxtExtractor);
	}

	@Test
	@DisplayName("Повторный вызов возвращает тот же экземпляр")
	void sameInstance() {
		assertSame(registry.forFormat(DocumentFormat.PDF), registry.forFormat(DocumentFormat.PDF));
	}

	@Test
	@DisplayName("null формат — ServerException")
	void nullFormat() {
		assertThrows(ServerException.class, () -> registry.forFormat(null));
	}
}
