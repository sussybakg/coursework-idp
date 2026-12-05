package org.coursework.mapper.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import java.time.Instant;

import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Маппинг Document -> DocumentDTO")
class DocumentMapperTest {

	private static Document document() {
		var owner = new org.coursework.model.entity.user.User("alice", "hash", new org.coursework.model.entity.user.RoleEntity("USER", "User", java.util.Set
		    .of()));
		var type = new DocumentTypeEntity("CONTRACT", "Договор");
		return new Document(owner, "contract.pdf", DocumentFormat.PDF, 1024, "abc123", "key-1", DocumentStatus.UPLOADED, Instant
		    .parse("2026-01-15T10:00:00Z"), type);
	}

	@Test
	@DisplayName("toDto переносит все поля")
	void toDtoAllFields() {
		DocumentMapper mapper = new DocumentMapper(mock(JsonSupport.class));
		DocumentDTO dto = mapper.toDto(document());

		assertNotNull(dto);
		assertEquals("contract.pdf", dto.originalFilename());
		assertEquals(DocumentFormat.PDF, dto.format());
		assertEquals(1024L, dto.sizeBytes());
		assertEquals("abc123", dto.sha256());
		assertEquals("key-1", dto.storageKey());
		assertEquals(DocumentStatus.UPLOADED, dto.status());
		assertEquals("2026-01-15T10:00:00Z", dto.uploadedAt());
		assertEquals("Договор", dto.documentType());
	}
}
