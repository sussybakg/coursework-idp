package org.coursework.service.document;

import java.util.Optional;
import lombok.NonNull;
import org.coursework.exception.request.BadRequestException;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.extractors.TextExtractorRegistry;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;

public class DocumentTextService {
	private final DocumentService documents;
	private final DocumentRepository repository;
	private final DocumentStorage storage;
	private final TextExtractorRegistry extractors;

	public DocumentTextService(@NonNull DocumentService documents, @NonNull DocumentRepository repository, @NonNull DocumentStorage storage,
	    @NonNull TextExtractorRegistry extractors) {
		this.documents = documents;
		this.repository = repository;
		this.storage = storage;
		this.extractors = extractors;
	}

	public DocumentTextDTO extractText(String storageKey, Principal principal, boolean ocrRequired) {
		return extractText(storageKey, principal, ocrRequired, false);
	}

	public DocumentTextDTO extractText(String storageKey, Principal principal, boolean ocrRequired, boolean refreshText) {
		Document document = documents.findByStorageKey(storageKey, principal);
		boolean requiresOcr = ocrRequired || document.getFormat().isImage();
		if (refreshText) {
			if (requiresOcr)
				throw new BadRequestException("Для повторного OCR сначала запустите распознавание");
			if (document.getStatus() == DocumentStatus.PROCESSING)
				throw new BadRequestException("Идёт распознавание, подождите");

			String text = extractLayer(document);
			repository.updateDocumentText(storageKey, text, TextSource.LAYER, true);
			return new DocumentTextDTO(text, TextSource.LAYER);
		}

		Optional<DocumentTextDTO> stored = repository.findText(storageKey);
		if (document.getStatus() == DocumentStatus.PROCESSING)
			throw new BadRequestException("Идёт распознавание, подождите");

		if (requiresOcr) {
			if (document.getStatus() != DocumentStatus.PROCESSED || stored.isEmpty() || stored.get().source() != TextSource.OCR || stored.get().text().isBlank())
				throw new BadRequestException("OCR ещё не выполнен: сначала запустите распознавание");
			return stored.get();
		}
		if (stored.isPresent())
			return stored.get();

		String text = extractLayer(document);
		repository.updateDocumentText(storageKey, text, TextSource.LAYER);
		return new DocumentTextDTO(text, TextSource.LAYER);
	}
	private String extractLayer(Document document) {
		return extractors.forFormat(document.getFormat()).extract(storage.read(document.getStorageKey()));
	}
}
