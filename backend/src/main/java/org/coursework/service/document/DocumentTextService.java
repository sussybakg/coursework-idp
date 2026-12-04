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
		Document document = documents.findByStorageKey(storageKey, principal);
		Optional<DocumentTextDTO> stored = repository.findText(storageKey).filter(t -> !t.text().isBlank());

		if (ocrRequired) {
			if (document.getStatus() == DocumentStatus.PROCESSING)
				throw new BadRequestException("Идёт распознавание, подождите");
			if (stored.isEmpty() || stored.get().source() != TextSource.OCR)
				throw new BadRequestException("OCR ещё не выполнен: сначала запустите распознавание");
			return stored.get();
		}
		if (stored.isPresent())
			return stored.get();

		String text = extractors.forFormat(document.getFormat()).extract(storage.read(storageKey));
		repository.updateDocumentText(storageKey, text, TextSource.LAYER);
		return new DocumentTextDTO(text, TextSource.LAYER);
	}
}
