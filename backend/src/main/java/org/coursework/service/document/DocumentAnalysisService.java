package org.coursework.service.document;

import java.util.List;
import lombok.NonNull;
import org.coursework.model.dto.document.DocumentAnalysis;
import org.coursework.model.dto.document.DocumentSummaryDTO;
import org.coursework.model.dto.document.DocumentTextDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.processing.analysis.Classification;
import org.coursework.processing.analysis.Classifier;
import org.coursework.processing.analysis.ExtractedField;
import org.coursework.processing.analysis.FieldExtractor;
import org.coursework.processing.analysis.Summarizer;
import org.coursework.repository.document.DocumentRepository;

public class DocumentAnalysisService {
	private final DocumentTextService texts;
	private final DocumentService documents;
	private final DocumentRepository repository;
	private final FieldExtractor fieldExtractor;
	private final Classifier classifier;
	private final Summarizer summarizer;

	public DocumentAnalysisService(@NonNull DocumentTextService texts, @NonNull DocumentService documents, @NonNull DocumentRepository repository,
	    @NonNull FieldExtractor fieldExtractor, @NonNull Classifier classifier, @NonNull Summarizer summarizer) {
		this.texts = texts;
		this.documents = documents;
		this.repository = repository;
		this.fieldExtractor = fieldExtractor;
		this.classifier = classifier;
		this.summarizer = summarizer;
	}

	public List<ExtractedField> extractFields(String storageKey, Principal principal, boolean ocrRequired) {
		return fieldExtractor.extract(texts.extractText(storageKey, principal, ocrRequired).text());
	}

	public Classification classify(String storageKey, Principal principal, boolean ocrRequired) {
		String text = texts.extractText(storageKey, principal, ocrRequired).text();
		return classifyAndSave(storageKey, text, fieldExtractor.extract(text));
	}

	public DocumentSummaryDTO summarize(String storageKey, Principal principal, boolean ocrRequired, int maxSentences) {
		String text = texts.extractText(storageKey, principal, ocrRequired).text();
		return new DocumentSummaryDTO(summarizer.summarize(text, fieldExtractor.extract(text), maxSentences));
	}

	/** Всё сразу для отчёта: текст извлекается один раз. */
	public DocumentAnalysis analyze(String storageKey, Principal principal, boolean ocrRequired, int maxSentences) {
		DocumentTextDTO text = texts.extractText(storageKey, principal, ocrRequired);
		List<ExtractedField> fields = fieldExtractor.extract(text.text());
		Classification classification = classifyAndSave(storageKey, text.text(), fields);
		String summary = summarizer.summarize(text.text(), fields, maxSentences);
		// документ читается после извлечения текста, чтобы статус в отчёте был свежим
		return new DocumentAnalysis(documents.findByStorageKey(storageKey, principal), text, fields, classification, summary);
	}

	private Classification classifyAndSave(String storageKey, String text, List<ExtractedField> fields) {
		Classification classification = classifier.classify(text, fields);
		repository.updateDocumentType(storageKey, classification.type());
		return classification;
	}
}
