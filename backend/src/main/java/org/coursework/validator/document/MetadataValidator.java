package org.coursework.validator.document;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.coursework.exception.request.ValidationException;
import org.coursework.model.dto.document.DocumentMetadata;

public class MetadataValidator {
	private static final HexFormat HEX = HexFormat.of();
	private static final String SHA_256_HEX = "[a-fA-F0-9]{64}";

	private final long maxBytes;

	public MetadataValidator() {
		this(org.coursework.config.ServerConfig.maxFileBytes());
	}

	public MetadataValidator(long maxBytes) {
		this.maxBytes = maxBytes;
	}

	public void validate(DocumentMetadata metadata, byte[] content) {
		if (metadata == null) {
			throw new ValidationException("Отсутствуют метаданные документа");
		}
		if (content == null || content.length == 0) {
			throw new ValidationException("Отсутствует содержимое документа");
		}

		if (content.length > maxBytes) {
			throw new ValidationException("Размер файла превышает лимит сервера (" + maxBytes + " байт)");
		}

		if (metadata.filename() == null || metadata.filename().isBlank()) {
			throw new ValidationException("Отсутствует имя файла");
		}

		if (metadata.format() == null) {
			throw new ValidationException("Отсутствует формат файла");
		}

		String expectedHash = metadata.sha256();
		if (expectedHash == null || expectedHash.isBlank()) {
			throw new ValidationException("Не указан хеш документа");
		}
		expectedHash = expectedHash.trim();
		if (!expectedHash.matches(SHA_256_HEX)) {
			throw new ValidationException("Некорректный формат SHA-256 хеша");
		}

		byte[] actualHash;
		try {
			actualHash = MessageDigest.getInstance("SHA-256").digest(content);
		} catch (NoSuchAlgorithmException e) {
			throw new ValidationException("SHA-256 не поддерживается JVM", e);
		}

		byte[] expectedBytes = HEX.parseHex(expectedHash);
		if (!MessageDigest.isEqual(actualHash, expectedBytes)) {
			throw new ValidationException("Хеш содержимого не совпадает с указанным в метаданных");
		}
	}
}
