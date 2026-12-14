package org.coursework.service.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.coursework.exception.access.NoPermissionException;
import org.coursework.exception.access.NotAuthorizedException;
import org.coursework.exception.document.DocumentNotFoundException;
import org.coursework.exception.document.StorageException;
import org.coursework.exception.request.BadRequestException;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentContent;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.user.Role;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentService")
class DocumentServiceTest {

	@Mock
	DocumentRepository repository;
	@Mock
	DocumentStorage storage;
	@Mock
	DocumentMapper mapper;
	@Mock
	OcrJobService ocrJobService;

	private DocumentService service;

	private static final Principal ADMIN = new Principal(1, "admin", Role.ADMIN);
	private static final Principal BOB = new Principal(2, "bob", Role.USER);

	@BeforeEach
	void setUp() {
		service = new DocumentService(repository, storage, mapper, ocrJobService);
	}

	private static User owner(long id) {
		RoleEntity role = new RoleEntity("USER", "User", java.util.Set.of());
		User u = User.builder().username("u" + id).hashedPassword("h").roleEntity(role).build();
		try {
			var f = User.class.getDeclaredField("id");
			f.setAccessible(true);
			f.setLong(u, id);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
		return u;
	}

	private static Document document(long ownerId, DocumentFormat format) {
		return new Document(owner(ownerId), "f." + format.name().toLowerCase(), 10, "sha", "key-1", DocumentStatus.UPLOADED, Instant
		    .parse("2026-01-01T00:00:00Z"), new DocumentTypeEntity("UNKNOWN", "—"));
	}

	@Test
	@DisplayName("upload: сохраняет в storage и БД")
	void uploadOk() {
		byte[] content = {1, 2, 3};
		when(storage.save(content)).thenReturn("key-1");
		when(repository.upload(any())).thenReturn(document(1, DocumentFormat.PDF));
		when(mapper.toDto(any())).thenReturn(new DocumentDTO("f.pdf", DocumentFormat.PDF, 3, "sha", "key-1", DocumentStatus.UPLOADED, "t", "—"));

		DocumentDTO dto = service.upload(ADMIN, "f.pdf", "sha", content);

		assertEquals("key-1", dto.storageKey());
		verify(storage).save(content);
		verify(repository).upload(any());
	}

	@Test
	@DisplayName("upload: откат storage при ошибке БД")
	void uploadRollbackOnDbError() {
		byte[] content = {1};
		when(storage.save(content)).thenReturn("key-1");
		when(repository.upload(any())).thenThrow(new RuntimeException("db fail"));

		assertThrows(RuntimeException.class, () -> service.upload(ADMIN, "f.pdf", "sha", content));
		verify(storage).delete("key-1");
	}

	@Test
	@DisplayName("upload: ошибка преобразования ответа не удаляет файл после записи в БД")
	void uploadKeepsFileAfterDbCommit() {
		byte[] content = {1};
		when(storage.save(content)).thenReturn("key-1");
		when(repository.upload(any())).thenReturn(document(1, DocumentFormat.PDF));
		when(mapper.toDto(any())).thenThrow(new IllegalStateException("mapping failed"));

		assertThrows(IllegalStateException.class, () -> service.upload(ADMIN, "f.pdf", "sha", content));
		verify(storage, never()).delete("key-1");
	}

	@Test
	@DisplayName("upload: сбой очистки сохраняется вместе с исходной ошибкой БД")
	void uploadKeepsDatabaseFailureWhenCleanupFails() {
		byte[] content = {1};
		var dbFailure = new IllegalStateException("db failed");
		var cleanupFailure = new StorageException("cleanup failed");
		when(storage.save(content)).thenReturn("key-1");
		when(repository.upload(any())).thenThrow(dbFailure);
		doThrow(cleanupFailure).when(storage).delete("key-1");

		var error = assertThrows(IllegalStateException.class, () -> service.upload(ADMIN, "f.pdf", "sha", content));
		assertSame(dbFailure, error);
		assertSame(cleanupFailure, error.getSuppressed()[0]);
	}

	@Test
	@DisplayName("delete: не найден — DocumentNotFoundException")
	void deleteNotFound() {
		when(repository.deleteByStorageKey("key-1", 2L)).thenReturn(false);

		assertThrows(DocumentNotFoundException.class, () -> service.delete("key-1", BOB));
	}

	@Test
	@DisplayName("delete: файл-сирота при ошибке storage не мешает удалению")
	void deleteOrphanOnStorageError() {
		when(repository.deleteByStorageKey(eq("key-1"), eq(2L))).thenReturn(true);
		doThrow(new StorageException("x")).when(storage).delete("key-1");

		service.delete("key-1", BOB);
		verify(repository).deleteByStorageKey("key-1", 2L);
		verify(storage).delete("key-1");
	}

	@Test
	@DisplayName("findByStorageKey: не найден — DocumentNotFoundException")
	void findByStorageKeyNotFound() {
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.empty());
		assertThrows(DocumentNotFoundException.class, () -> service.findByStorageKey("key-1", ADMIN));
	}

	@Test
	@DisplayName("findByStorageKey: чужой документ — NoPermissionException")
	void findByStorageKeyNoAccess() {
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.of(document(999, DocumentFormat.PDF)));
		assertThrows(NoPermissionException.class, () -> service.findByStorageKey("key-1", BOB));
	}

	@Test
	void supervisorCanReadOtherOwnersButCannotDeleteThem() {
		Principal supervisor = new Principal(3, "supervisor", Role.SUPERVISOR);
		Document doc = document(999, DocumentFormat.PDF);
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.of(doc));
		when(repository.deleteByStorageKey("key-1", 3L)).thenReturn(false);
		assertSame(doc, service.findByStorageKey("key-1", supervisor));
		assertThrows(DocumentNotFoundException.class, () -> service.delete("key-1", supervisor));
		verify(repository, never()).deleteByStorageKey("key-1");
	}

	@Test
	void uploadCanonicalizesHash() {
		byte[] content = {1};
		when(storage.save(content)).thenReturn("key-1");
		when(repository.upload(any())).thenReturn(document(1, DocumentFormat.PDF));
		service.upload(ADMIN, "f.pdf", "ABCDEF", content);
		verify(repository).upload(org.mockito.ArgumentMatchers.argThat(data -> data.sha256().equals("abcdef")));
	}

	@Test
	@DisplayName("findByStorageKey: null principal — NotAuthorizedException")
	void findByStorageKeyUnauthorized() {
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.of(document(2, DocumentFormat.PDF)));
		assertThrows(NotAuthorizedException.class, () -> service.findByStorageKey("key-1", null));
	}

	@Test
	@DisplayName("findByStorageKeyWithContent: возвращает содержимое из storage")
	void findByStorageKeyWithContent() {
		Document doc = document(2, DocumentFormat.PDF);
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.of(doc));
		when(storage.read("key-1")).thenReturn(new byte[]{9});

		DocumentContent content = service.findByStorageKeyWithContent("key-1", BOB);

		assertEquals(doc, content.document());
		assertEquals(1, content.content().length);
	}

	@Test
	@DisplayName("startOcr: DOCX не поддерживает OCR")
	void startOcrRejectsDocx() {
		Document doc = document(2, DocumentFormat.DOCX);
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.of(doc));

		assertThrows(BadRequestException.class, () -> service.startOcr("key-1", BOB));
		verify(ocrJobService, never()).start(any());
	}

	@ParameterizedTest
	@EnumSource(value = DocumentFormat.class, names = {"PDF", "JPG", "PNG"})
	@DisplayName("startOcr: PDF, JPG и PNG передаются в очередь OCR")
	void startOcrOk(DocumentFormat format) {
		Document doc = document(2, format);
		when(repository.findByStorageKey("key-1")).thenReturn(Optional.of(doc));

		service.startOcr("key-1", BOB);

		verify(ocrJobService).start(doc);
	}
}
