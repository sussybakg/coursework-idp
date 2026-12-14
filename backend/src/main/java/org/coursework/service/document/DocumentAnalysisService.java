package org.coursework.service.document;

import java.util.List;
import lombok.NonNull;
import org.coursework.model.dto.analysis.DocumentAnalysis;
import org.coursework.model.dto.analysis.DocumentSummaryDTO;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.classification.Classifier;
import org.coursework.processing.analysis.fields.ExtractedField;
import org.coursework.processing.analysis.fields.FieldExtractor;
import org.coursework.processing.analysis.summary.Summarizer;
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
		return fieldsOf(storageKey, texts.extractText(storageKey, principal, ocrRequired).text());
	}

	public Classification classify(String storageKey, Principal principal, boolean ocrRequired) {
		String text = texts.extractText(storageKey, principal, ocrRequired).text();
		return classifyAndSave(storageKey, text, fieldsOf(storageKey, text));
	}

	public DocumentSummaryDTO summarize(String storageKey, Principal principal, boolean ocrRequired, int maxSentences) {
		String text = texts.extractText(storageKey, principal, ocrRequired).text();
		return new DocumentSummaryDTO(summarizer.summarize(text, fieldsOf(storageKey, text), maxSentences));
	}

	public DocumentAnalysis analyze(String storageKey, Principal principal, boolean ocrRequired, int maxSentences) {
		DocumentTextDTO text = texts.extractText(storageKey, principal, ocrRequired);
		List<ExtractedField> fields = fieldsOf(storageKey, text.text());
		Classification classification = classifyAndSave(storageKey, text.text(), fields);
		String summary = summarizer.summarize(text.text(), fields, maxSentences);

		return new DocumentAnalysis(documents.findByStorageKey(storageKey, principal), text, fields, classification, summary);
	}

	List<ExtractedField> fieldsOf(String storageKey, String text) {
		return repository.findFields(storageKey, text).orElseGet(() -> {
			List<ExtractedField> fields = fieldExtractor.extract(text);
			repository.saveFields(storageKey, text, fields);
			return fields;
		});
	}

	private Classification classifyAndSave(String storageKey, String text, List<ExtractedField> fields) {
		Classification classification = classifier.classify(text, fields);
		repository.updateDocumentType(storageKey, text, classification.type());
		return classification;
	}
}
