package org.coursework.model;

import java.time.Instant;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.Report;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class NormalizedModelTest {
	@Test
	void formatComesFromLastExtension() {
		var doc = new Document(mock(User.class), "scan.01.JpEg", 5, "hash", "key", DocumentStatus.UPLOADED, Instant.EPOCH, mock(DocumentTypeEntity.class));
		assertEquals(DocumentFormat.JPG, doc.getFormat());
	}

	@Test
	void reportUsesSnapshotNameWithoutSourceLookup() {
		var report = new Report(mock(User.class), "Акт № 5.docx", "pdf-key", 12, Instant.EPOCH);
		assertEquals("Акт № 5.docx", report.getSourceFilename());
		assertEquals("Отчёт по документу: Акт № 5.docx", report.getTitle());
		assertEquals("pdf-key", report.getStorageKey());
	}
}
