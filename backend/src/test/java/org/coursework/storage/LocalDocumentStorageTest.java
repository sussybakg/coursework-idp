package org.coursework.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.coursework.exception.document.StorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("LocalDocumentStorage")
class LocalDocumentStorageTest {

	@TempDir
	Path root;

	private LocalDocumentStorage storage;

	@BeforeEach
	void setUp() {
		storage = new LocalDocumentStorage(root);
	}

	@Test
	@DisplayName("save + read возвращают те же байты")
	void saveAndRead() {
		byte[] content = "hello".getBytes();
		String key = storage.save(content);

		assertArrayEquals(content, storage.read(key));
	}

	@Test
	@DisplayName("два save дают разные ключи")
	void uniqueKeys() {
		String k1 = storage.save(new byte[]{1});
		String k2 = storage.save(new byte[]{2});
		assertNotEquals(k1, k2);
	}

	@Test
	@DisplayName("delete удаляет файл")
	void deleteRemovesFile() {
		String key = storage.save(new byte[]{1});
		storage.delete(key);

		assertThrows(StorageException.class, () -> storage.read(key));
	}

	@Test
	@DisplayName("delete несуществующего — StorageException")
	void deleteMissing() {
		assertThrows(StorageException.class, () -> storage.delete("00000000-0000-0000-0000-000000000000"));
	}

	@Test
	@DisplayName("невалидный ключ — StorageException (path traversal)")
	void invalidKey() {
		assertThrows(StorageException.class, () -> storage.read("../etc/passwd"));
		assertThrows(StorageException.class, () -> storage.read("not-a-uuid"));
		assertThrows(StorageException.class, () -> storage.read(null));
	}

	@Test
	@DisplayName("listAll игнорирует .tmp и не-UUID файлы")
	void listAllFilters() throws Exception {
		String key = storage.save(new byte[]{1});
		Files.write(root.resolve("tmp-file.tmp"), new byte[]{1});
		Files.write(root.resolve("not-uuid.txt"), new byte[]{1});

		var files = storage.listAll().toList();

		assertEquals(1, files.size());
		assertEquals(key, files.get(0).key());
		assertTrue(files.get(0).sizeBytes() > 0);
	}

	@Test
	@DisplayName("save возвращает ключ, соответствующий UUID-формату")
	void saveReturnsUuid() {
		String key = storage.save(new byte[]{1});
		assertTrue(key.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"));
	}
}
