package org.coursework.service.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.coursework.exception.request.BadRequestException;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;
import org.coursework.model.enums.user.Role;
import org.coursework.processing.extractors.TextExtractor;
import org.coursework.processing.extractors.TextExtractorRegistry;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentTextService")
class DocumentTextServiceTest {

	@Mock
	DocumentService documents;
	@Mock
	DocumentRepository repository;
	@Mock
	DocumentStorage storage;
	@Mock
	TextExtractorRegistry extractors;
	@Mock
	TextExtractor extractor;

	private DocumentTextService service;

	private static final Principal BOB = new Principal(2, "bob", Role.USER);

	@BeforeEach
	void setUp() {
		service = new DocumentTextService(documents, repository, storage, extractors);
	}

	private static Document document(DocumentStatus status, DocumentFormat format) {
		RoleEntity role = new RoleEntity("USER", "User", java.util.Set.of());
		User owner = User.builder().username("bob").hashedPassword("h").roleEntity(role).build();
		try {
			var f = User.class.getDeclaredField("id");
			f.setAccessible(true);
			f.setLong(owner, 2);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
		return new Document(owner, "f." + format.name().toLowerCase(), format, 10, "sha", "key-1", status, Instant
		    .parse("2026-01-01T00:00:00Z"), new DocumentTypeEntity("UNKNOWN", "—"));
	}

	@Test
	@DisplayName("ocrRequired + PROCESSING — BadRequestException")
	void ocrProcessing() {
		Document doc = document(DocumentStatus.PROCESSING, DocumentFormat.PDF);
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(doc);
		when(repository.findText("key-1")).thenReturn(Optional.empty());

		assertThrows(BadRequestException.class, () -> service.extractText("key-1", BOB, true));
	}

	@Test
	@DisplayName("ocrRequired, но текста OCR ещё нет — BadRequestException")
	void ocrNotReady() {
		Document doc = document(DocumentStatus.UPLOADED, DocumentFormat.PDF);
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(doc);
		when(repository.findText("key-1")).thenReturn(Optional.of(new DocumentTextDTO("layer", TextSource.LAYER)));

		assertThrows(BadRequestException.class, () -> service.extractText("key-1", BOB, true));
	}

	@Test
	@DisplayName("ocrRequired + текст OCR готов — возвращает его")
	void ocrReady() {
		Document doc = document(DocumentStatus.PROCESSED, DocumentFormat.PDF);
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(doc);
		when(repository.findText("key-1")).thenReturn(Optional.of(new DocumentTextDTO("ocr-text", TextSource.OCR)));

		DocumentTextDTO result = service.extractText("key-1", BOB, true);

		assertEquals("ocr-text", result.text());
		assertEquals(TextSource.OCR, result.source());
	}

	@Test
	@DisplayName("без OCR + кэш есть — возвращает кэш, не читает storage")
	void cachedLayer() {
		Document doc = document(DocumentStatus.UPLOADED, DocumentFormat.PDF);
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(doc);
		when(repository.findText("key-1")).thenReturn(Optional.of(new DocumentTextDTO("cached", TextSource.LAYER)));

		DocumentTextDTO result = service.extractText("key-1", BOB, false);

		assertEquals("cached", result.text());
		verify(storage, never()).read(any());
	}

	@Test
	@DisplayName("без OCR + кэша нет — извлекает и сохраняет")
	void extractLayer() {
		Document doc = document(DocumentStatus.UPLOADED, DocumentFormat.TXT);
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(doc);
		when(repository.findText("key-1")).thenReturn(Optional.empty());
		when(extractors.forFormat(DocumentFormat.TXT)).thenReturn(extractor);
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenReturn("hello");

		DocumentTextDTO result = service.extractText("key-1", BOB, false);

		assertEquals("hello", result.text());
		assertEquals(TextSource.LAYER, result.source());
		verify(repository).updateDocumentText("key-1", "hello", TextSource.LAYER);
	}
	@Test
	void refreshLayerReplacesPreviouslyRecognizedText() {
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(document(DocumentStatus.PROCESSED, DocumentFormat.PDF));
		when(extractors.forFormat(DocumentFormat.PDF)).thenReturn(extractor);
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenReturn("fresh");

		assertEquals(new DocumentTextDTO("fresh", TextSource.LAYER), service.extractText("key-1", BOB, false, true));
		verify(repository, never()).findText("key-1");
		verify(repository).updateDocumentText("key-1", "fresh", TextSource.LAYER, true);
	}

	@Test
	void imageRequiresOcrEvenWithoutOcrFlag() {
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(document(DocumentStatus.UPLOADED, DocumentFormat.JPG));
		when(repository.findText("key-1")).thenReturn(Optional.empty());

		assertThrows(BadRequestException.class, () -> service.extractText("key-1", BOB, false));
		verify(storage, never()).read(any());
	}

	@Test
	void cachedImageTextIsAvailableForReportWithoutOcrFlag() {
		when(documents.findByStorageKey("key-1", BOB)).thenReturn(document(DocumentStatus.PROCESSED, DocumentFormat.PNG));
		var recognized = new DocumentTextDTO("Распознанный текст", TextSource.OCR);
		when(repository.findText("key-1")).thenReturn(Optional.of(recognized));

		assertEquals(recognized, service.extractText("key-1", BOB, false));
		verify(storage, never()).read(any());
	}

}
