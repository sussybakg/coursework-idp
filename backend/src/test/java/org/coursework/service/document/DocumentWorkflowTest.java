package org.coursework.service.document;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;
import java.util.Map;
import org.coursework.mapper.JsonSupport;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.analysis.DocumentAnalysis;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.document.DocumentStatusDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.*;
import org.coursework.model.enums.user.Role;
import org.coursework.network.action.analysis.WorkflowAction;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.*;
import org.coursework.security.Permission;
import org.junit.jupiter.api.Test;

class DocumentWorkflowTest {
	private final DocumentService documents = mock(DocumentService.class);
	private final DocumentTextService texts = mock(DocumentTextService.class);
	private final DocumentAnalysisService analysis = mock(DocumentAnalysisService.class);
	private final Principal owner = new Principal(2L, "user", Role.USER);
	private final DocumentWorkflow workflow = new DocumentWorkflow(documents, texts, analysis);
	private final JsonSupport json = new JsonSupport();
	private final WorkflowAction action = new WorkflowAction(workflow, new DocumentMapper(json), json);

	private String execute(Operation operation) {
		var request = new Request(1, operation, "{\"storageKey\":\"key\",\"ocrRequired\":false,\"maxSentences\":10}");
		var result = action.execute(request, new RequestContext(owner)).response();
		assertTrue(result.success());
		return result.data();
	}

	@Test
	void detectsRejectedCandidates() {
		String text = "ИНН 7707083894 КПП 12 дата 31.02.2025";
		when(texts.extractText("key", owner, false)).thenReturn(new DocumentTextDTO(text, TextSource.LAYER));
		when(analysis.fieldsOf("key", text)).thenReturn(RegexFieldExtractor.withStandardRules().extract(text));
		String output = execute(Operation.VALIDATE_FIELDS);
		assertTrue(output.contains("31.02.2025"));
		assertTrue(output.contains("7707083894"));
		assertTrue(output.contains("КПП"));
	}

	@Test
	void acceptsValidFields() {
		String text = "ИНН 7707083893 КПП 123456789 29.02.2024";
		assertTrue(FieldValidation.check(text, RegexFieldExtractor.withStandardRules().extract(text)).issues().isEmpty());
	}

	@Test
	void rejectsShortInnAndWarnsOnZeroAmount() {
		String text = "инн: 123 сумма 0 руб.";
		var result = FieldValidation.check(text, RegexFieldExtractor.withStandardRules().extract(text));
		assertEquals(2, result.issues().size());
	}

	@Test
	void warnsOnMissingFields() {
		assertFalse(FieldValidation.check("нет полей", List.of()).issues().isEmpty());
	}

	@Test
	void aggregatesOnlyVisibleDocuments() {
		var doc = new DocumentDTO("a", DocumentFormat.PDF, 10, "hash", "key", DocumentStatus.PROCESSED, "", "Счёт");
		when(documents.findAll(owner)).thenReturn(List.of(doc, doc));
		var stats = json.read(execute(Operation.GET_DOCUMENT_STATISTICS), org.coursework.network.protocol.DocumentResults.Statistics.class);
		assertEquals(2, stats.total());
		assertEquals(Map.of("Счёт", 2), stats.byType());
		assertEquals(Map.of("PROCESSED", 2), stats.byStatus());
		verify(documents).findAll(owner);
		assertEquals(Permission.DOCUMENT_ANALYSIS, action.getPermission());
	}

	@Test
	void returnsAllPartsWithoutSerializingEntity() {
		var result = new DocumentAnalysis(mock(Document.class), new DocumentTextDTO("Счёт 1", TextSource.LAYER), List
		    .of(new ExtractedField(FieldType.DOC_NUMBER, "1")), new Classification(DocumentType.INVOICE, .9), "Итог");
		when(analysis.analyze("key", owner, false, 10)).thenReturn(result);
		var dto = json.read(execute(Operation.ANALYZE_DOCUMENT), org.coursework.network.protocol.DocumentResults.AnalysisResult.class);
		assertEquals(result.fields(), dto.fields());
		assertEquals("Счёт 1", dto.text());
		assertEquals(result.classification(), dto.classification());
		assertEquals("Итог", dto.summary());
	}

	private void image(DocumentStatus status) {
		var doc = mock(Document.class);
		when(doc.getFormat()).thenReturn(DocumentFormat.PNG);
		when(doc.getStatus()).thenReturn(status);
		when(documents.findByStorageKey("key", owner)).thenReturn(doc);
		when(documents.getDocumentStatus("key", owner)).thenReturn(new DocumentStatusDTO(status, TextSource.OCR));
	}

	@Test
	void startsImageRecognitionWithoutClientFlag() {
		image(DocumentStatus.UPLOADED);
		assertEquals("\"WAIT\"", execute(Operation.PREPARE_TEXT));
		verify(documents).startOcr("key", owner);
	}

	@Test
	void doesNotStartSecondJob() {
		image(DocumentStatus.PROCESSING);
		assertEquals("\"WAIT\"", execute(Operation.PREPARE_TEXT));
		verify(documents, never()).startOcr(any(), any());
	}

	@Test
	void reusesTextUnlessRefreshRequested() {
		image(DocumentStatus.PROCESSED);
		assertEquals("\"READY\"", execute(Operation.PREPARE_TEXT));
		verify(documents, never()).startOcr(any(), any());
		assertEquals(org.coursework.network.protocol.DocumentResults.Preparation.WAIT, workflow.prepare("key", owner, false, true));
		verify(documents).startOcr("key", owner);
	}
}
