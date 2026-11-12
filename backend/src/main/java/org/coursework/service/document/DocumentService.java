package org.coursework.service.document;

import java.nio.charset.Charset;
import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.*;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentContent;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.user.Role;
import org.coursework.processing.analysis.Classification;
import org.coursework.processing.analysis.Classifier;
import org.coursework.processing.analysis.ExtractedField;
import org.coursework.processing.analysis.FieldExtractor;
import org.coursework.processing.extractors.*;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;

@Log4j2
public class DocumentService {
	private final DocumentRepository repository;
	private final DocumentStorage storage;
	private final DocumentMapper mapper;
	private final FieldExtractor fieldExtractor;
	private final Classifier classifier;
	private final Charset documentCharset;
	private final PaddleOcr paddleOcr;

	public DocumentService(@NonNull DocumentRepository repository, @NonNull DocumentStorage storage, @NonNull DocumentMapper mapper,
	    @NonNull FieldExtractor fieldExtractor, @NonNull Classifier classifier, @NonNull Charset documentCharset, @NonNull PaddleOcr paddleOcr) {
		this.repository = repository;
		this.storage = storage;
		this.mapper = mapper;
		this.fieldExtractor = fieldExtractor;
		this.classifier = classifier;
		this.documentCharset = documentCharset;
		this.paddleOcr = paddleOcr;
	}

	public DocumentDTO upload(Principal principal, String originalFilename, String sha256, DocumentFormat format, byte[] content) {
		String storageKey = storage.save(content);

		NewDocument data = new NewDocument(principal.id(), originalFilename, format, content.length, sha256, storageKey, null);

		try {
			return mapper.toDto(repository.upload(data));
		} catch (Exception e) {
			storage.delete(storageKey);
			throw e;
		}
	}

	public void delete(String storageKey, Principal principal) {
		boolean deleted = isAdmin(principal) ? repository.deleteByStorageKey(storageKey) : repository.deleteByStorageKey(storageKey, principal.id());
		if (!deleted)
			throw new DocumentNotFoundException("Документ с storageKey = " + storageKey + " не удален");
		try {
			storage.delete(storageKey);
		} catch (StorageException e) {
			log.warn("Файл-сирота: {}", storageKey, e);
		}
	}

	public List<DocumentDTO> findAll(Principal principal) {
		if (isAdmin(principal)) {
			return repository.findAll().stream().map(mapper::toDto).toList();
		}

		return repository.findAll(principal.id()).stream().map(mapper::toDto).toList();
	}

	public Document findByStorageKey(String storageKey, Principal principal) {
		Document document = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
		if (!hasAccessToDocument(document, principal))
			throw new NoPermissionException("Недостаточно прав для получения документа");
		return document;
	}

	public DocumentContent findByStorageKeyWithContent(String storageKey, Principal principal) {
		Document document = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
		if (!hasAccessToDocument(document, principal))
			throw new NoPermissionException("Недостаточно прав для получения документа");
		return new DocumentContent(document, storage.read(document.getStorageKey()));
	}

	public List<DocumentDTO> findDuplicates(Principal principal) {
		if (isAdmin(principal)) {
			return repository.findDuplicates().stream().map(mapper::toDto).toList();
		}

		return repository.findDuplicates(principal.id()).stream().map(mapper::toDto).toList();
	}

	public List<ExtractedField> extractFields(String storageKey, Principal principal, boolean ocrRequired) {
		return fieldExtractor.extract(extractDocumentText(storageKey, principal, ocrRequired));
	}

	public Classification classifyDocument(String storageKey, Principal principal, boolean ocrRequired) {
		String documentText = extractDocumentText(storageKey, principal, ocrRequired);
		List<ExtractedField> extractedFields = fieldExtractor.extract(documentText);
		return classifier.classify(documentText, extractedFields);
	}

	private TextExtractor getTextExtractor(DocumentFormat format, boolean ocrRequired) {
		if (format == null) {
			throw new ServerException("Ошибка получения экстрактора текста");
		}

		return switch (format) {
			case DOCX -> new DocxExtractor();
			case PDF -> ocrRequired ? new PdfOcrExtractor(paddleOcr) : new PdfExtractor();
			case TXT -> new TxtExtractor(documentCharset);
			default -> throw new ServerException("Реализация экстрактора для данного типа файлов не найдена");
		};
	}

	private String extractDocumentText(String storageKey, Principal principal, boolean ocrRequired) {
		Document document = findByStorageKey(storageKey, principal);
		String documentText = document.getDocumentText();
		if (documentText == null || documentText.isEmpty()) {
			documentText = getTextExtractor(document.getFormat(), ocrRequired).extract(storage.read(document.getStorageKey()));
			repository.updateDocumentText(document.getId(), documentText);
			return documentText;
		} else {
			return documentText;
		}
	}

	private boolean hasAccessToDocument(Document document, Principal principal) {
		return isAdmin(principal) || principal.id() == document.getOwner().getId();
	}

	private boolean isAdmin(Principal principal) {
		if (principal == null)
			throw new UserNotFoundException("Пользователь не авторизован");
		return principal.role().equals(Role.ADMIN);
	}
}
