package org.coursework.service.document;

import java.util.Map;
import org.coursework.network.protocol.DocumentResults.*;
import java.util.TreeMap;
import java.util.List;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.processing.analysis.fields.FieldValidation;

public record DocumentWorkflow(DocumentService documents, DocumentTextService texts, DocumentAnalysisService analysis) {
	public Preparation prepare(String key, Principal user, boolean requestOcr, boolean refresh) {
		var document = documents.findByStorageKey(key, user);
		boolean ocr = requestOcr || document.getFormat().isImage();
		if (document.getStatus() == DocumentStatus.PROCESSING)
			return Preparation.WAIT;
		if (ocr) {
			var status = documents.getDocumentStatus(key, user);
			if (status.status() == DocumentStatus.PROCESSING)
				return Preparation.WAIT;
			if (refresh || !status.ocrReady()) {
				documents.startOcr(key, user);
				return Preparation.WAIT;
			}
		} else if (refresh) {
			texts.extractText(key, user, false, true);
		}
		return Preparation.READY;
	}

	public AnalysisResult analyze(String key, Principal user, boolean ocr, int limit) {
		var result = analysis.analyze(key, user, ocr, Math.max(1, Math.min(50, limit)));
		return new AnalysisResult(result.text().text(), result.classification(), result.fields(), result.summary());
	}

	public ValidationResult validate(String key, Principal user, boolean ocr) {
		var text = texts.extractText(key, user, ocr);
		return FieldValidation.check(text.text(), analysis.fieldsOf(key, text.text()));
	}

	public Statistics statistics(Principal user) {
		List<DocumentDTO> visible = documents.findAll(user);
		Map<String, Integer> types = new TreeMap<>();
		Map<String, Integer> states = new TreeMap<>();
		for (var doc : visible) {
			types.merge(doc.documentType() == null ? "Не определён" : doc.documentType(), 1, Integer::sum);
			states.merge(doc.status().name(), 1, Integer::sum);
		}
		return new Statistics(visible.size(), types, states);
	}
}
