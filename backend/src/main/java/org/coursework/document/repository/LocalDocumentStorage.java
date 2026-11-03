
package org.coursework.document.repository;

import org.coursework.exception.StorageException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

public class LocalDocumentStorage implements DocumentStorage {
    private static final Pattern KEY = Pattern.compile(
            "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"
    );

    private final Path root;

    public LocalDocumentStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();

        try {
            Files.createDirectories(this.root);
        } catch (IOException e) {
            throw new StorageException("Не удалось создать корневую директорию", e);
        }
    }

    @Override
    public String save(byte[] content) {
        String key = UUID.randomUUID().toString();
        Path target = pathOf(key);
        Path tmp = null;

        try {
            Files.createDirectories(target.getParent());
            tmp = Files.createTempFile(target.getParent(), "upload-", ".tmp");
            Files.write(tmp, content);
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);

            return key;
        } catch (IOException e) {
            throw new StorageException("Ошибка сохранения файла", e);
        } finally {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public byte[] read(String key) {
        try {
            return Files.readAllBytes(pathOf(key));
        } catch (NoSuchFileException e) {
            throw new StorageException("Файл не найден", e);
        } catch (IOException e) {
            throw new StorageException("Ошибка чтения файла", e);
        }
    }

    @Override
    public void delete(String key) {
        Path target = pathOf(key);

        try {
            Files.delete(target);
            deleteEmptyParentDirectories(target.getParent());
        } catch (NoSuchFileException e) {
            throw new StorageException("Файл не найден", e);
        } catch (IOException e) {
            throw new StorageException("Не удалось удалить файл", e);
        }
    }

    private void deleteEmptyParentDirectories(Path directory) throws IOException {
        while (!directory.equals(root)) {
            try (var entries = Files.list(directory)) {
                if (entries.findAny().isPresent()) {
                    break;
                }
            }

            Files.delete(directory);
            directory = directory.getParent();
        }
    }

    private Path pathOf(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new StorageException("Некорректный ключ файла");
        }

        Path path = root.resolve(key.substring(0, 2))
                .resolve(key.substring(2, 4))
                .resolve(key)
                .normalize();

        if (!path.startsWith(root)) {
            throw new StorageException("Некорректный ключ файла");
        }

        return path;
    }
}
