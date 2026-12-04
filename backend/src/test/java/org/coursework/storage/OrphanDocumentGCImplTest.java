package org.coursework.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.coursework.exception.document.StorageException;
import org.coursework.repository.document.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrphanDocumentGC")
class OrphanDocumentGCImplTest {

	@Mock
	DocumentRepository repository;

	@TempDir
	Path root;

	private LocalDocumentStorage storage;

	@BeforeEach
	void setUp() {
		storage = new LocalDocumentStorage(root);
	}

	@Test
	@DisplayName("пустая БД и файлы в хранилище — StorageException (защита)")
	void emptyDbGuard() {
		storage.save(new byte[]{1});
		when(repository.findAllStorageKeys()).thenReturn(List.of());

		OrphanDocumentGC gc = new OrphanDocumentGC(repository, storage, Duration.ZERO, 100, false);

		assertThrows(StorageException.class, gc::collect);
	}

	@Test
	@DisplayName("dry-run не удаляет файлы")
	void dryRun() {
		String orphan = storage.save(new byte[]{1});
		when(repository.findAllStorageKeys()).thenReturn(List.of("00000000-0000-0000-0000-000000000000"));

		OrphanDocumentGC gc = new OrphanDocumentGC(repository, storage, Duration.ZERO, 100, true);
		gc.collect();

		assertEquals(1, storage.listAll().count());
	}

	@Test
	@DisplayName("файлы моложе grace period не трогаются")
	void youngFilesSkipped() {
		String key = storage.save(new byte[]{1});
		when(repository.findAllStorageKeys()).thenReturn(List.of("00000000-0000-0000-0000-000000000000"));

		OrphanDocumentGC gc = new OrphanDocumentGC(repository, storage, Duration.ofHours(1), 100, false);
		gc.collect();

		assertEquals(1, storage.listAll().count());
	}

	@Test
	@DisplayName("известные БД-файлы не трогаются")
	void knownFilesSkipped() {
		String key = storage.save(new byte[]{1});
		when(repository.findAllStorageKeys()).thenReturn(List.of(key));

		OrphanDocumentGC gc = new OrphanDocumentGC(repository, storage, Duration.ZERO, 100, false);
		gc.collect();

		assertEquals(1, storage.listAll().count());
	}
}
