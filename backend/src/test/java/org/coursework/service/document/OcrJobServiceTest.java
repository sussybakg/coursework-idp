package org.coursework.service.document;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Map;

import org.coursework.exception.request.BadRequestException;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.extractors.TextExtractor;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("OcrJobService")
class OcrJobServiceTest {

	@Mock
	DocumentRepository repository;
	@Mock
	DocumentStorage storage;
	@Mock
	TextExtractor extractor;

	private OcrJobService service;

	@BeforeEach
	void setUp() {
		service = new OcrJobService(repository, storage, Map.of(DocumentFormat.PDF, extractor));
	}

	@AfterEach
	void tearDown() {
		service.close();
	}

	private static Document document() {
		RoleEntity role = new RoleEntity("USER", "User", java.util.Set.of());
		User owner = User.builder().username("bob").hashedPassword("h").roleEntity(role).build();
		try {
			var f = User.class.getDeclaredField("id");
			f.setAccessible(true);
			f.setLong(owner, 2);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
		return new Document(owner, "f.pdf", 10, "sha", "key-1", DocumentStatus.UPLOADED, Instant
		    .parse("2026-01-01T00:00:00Z"), new DocumentTypeEntity("UNKNOWN", "—"));
	}

	@Test
	@DisplayName("успешный OCR: PROCESSING -> updateDocumentText -> PROCESSED")
	void ocrSuccess() throws InterruptedException {
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenReturn("text\u0000more");

		service.start(document());

		verify(repository).updateStatus("key-1", DocumentStatus.PROCESSING);
		verify(repository, timeout(2000)).updateDocumentText(eq("key-1"), eq("textmore"), eq(TextSource.OCR));
	}

	@Test
	@DisplayName("двойной запуск — BadRequestException")
	void doubleStart() {
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenAnswer(inv -> {
			Thread.sleep(300);
			return "text";
		});

		service.start(document());
		assertThrows(BadRequestException.class, () -> service.start(document()));
	}

	@Test
	@DisplayName("ошибка OCR — updateStatus(FAILED)")
	void ocrFailed() throws InterruptedException {
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenThrow(new RuntimeException("boom"));

		service.start(document());

		verify(repository, timeout(2000)).updateStatus("key-1", DocumentStatus.FAILED);
	}

	@Test
	void emptyTextMarksDocumentFailed() {
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenReturn("   ");
		service.start(document());
		verify(repository, timeout(2000)).updateStatus("key-1", DocumentStatus.FAILED);
		verify(repository, org.mockito.Mockito.never()).updateDocumentText(org.mockito.ArgumentMatchers.eq("key-1"), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(TextSource.OCR));
	}

	@Test
	void outOfMemoryMarksDocumentFailed() {
		when(storage.read("key-1")).thenReturn(new byte[]{1});
		when(extractor.extract(any())).thenThrow(new OutOfMemoryError("Java heap space"));

		service.start(document());

		verify(repository, timeout(2000)).updateStatus("key-1", DocumentStatus.FAILED);
	}

	@Test
	@DisplayName("ошибка обновления статуса PROCESSING — откат и проброс")
	void statusUpdateFails() {
		doThrow(new RuntimeException("db")).when(repository).updateStatus("key-1", DocumentStatus.PROCESSING);

		assertThrows(RuntimeException.class, () -> service.start(document()));
	}
}
