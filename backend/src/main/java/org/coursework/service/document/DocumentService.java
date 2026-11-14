package org.coursework.service.document;

import java.nio.charset.Charset;
import java.util.List;
import java.util.Optional;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.*;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentContent;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.document.DocumentSummaryDTO;
import org.coursework.model.dto.document.DocumentTextDTO;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;
import org.coursework.model.enums.user.Role;
import org.coursework.processing.analysis.Classification;
import org.coursework.processing.analysis.Classifier;
import org.coursework.processing.analysis.ExtractedField;
import org.coursework.processing.analysis.FieldExtractor;
import org.coursework.processing.analysis.Summarizer;
import org.coursework.processing.extractors.*;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;

@Log4j2
public class DocumentService {
	private final DocumentRepository repository;
	private final DocumentStorage storage;
	private final DocumentMapper mapper;
    private final OcrJobService ocrJobService;
	private final FieldExtractor fieldExtractor;
	private final Classifier classifier;
	private final Summarizer summarizer;
	private final Charset documentCharset;

	public DocumentService(@NonNull DocumentRepository repository, @NonNull DocumentStorage storage, @NonNull DocumentMapper mapper,
        @NonNull OcrJobService ocrJobService, @NonNull FieldExtractor fieldExtractor, @NonNull Classifier classifier,
        @NonNull Summarizer summarizer, @NonNull Charset documentCharset) {
		this.repository = repository;
		this.storage = storage;
		this.mapper = mapper;
        this.ocrJobService = ocrJobService;
		this.fieldExtractor = fieldExtractor;
		this.classifier = classifier;
		this.summarizer = summarizer;
		this.documentCharset = documentCharset;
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
		return fieldExtractor.extract(extractDocumentText(storageKey, principal, ocrRequired).text());
	}

	public Classification classifyDocument(String storageKey, Principal principal, boolean ocrRequired) {
		String documentText = extractDocumentText(storageKey, principal, ocrRequired).text();
		List<ExtractedField> extractedFields = fieldExtractor.extract(documentText);
		Classification classification = classifier.classify(documentText, extractedFields);
        repository.updateDocumentType(storageKey, classification.type());
        return classification;
	}

    public DocumentTextDTO extractText(String storageKey, Principal principal, boolean ocrRequired) {
        return extractDocumentText(storageKey, principal, ocrRequired);
    }

    public DocumentSummaryDTO summarize(String storageKey, Principal principal, boolean ocrRequired, int maxSentences) {
        DocumentTextDTO textDto = extractDocumentText(storageKey, principal, ocrRequired);
        List<ExtractedField> fields = fieldExtractor.extract(textDto.text());
        String summary = summarizer.summarize(textDto.text(), fields, maxSentences);
        return new DocumentSummaryDTO(summary);
    }

    public void startOcr(String storageKey, Principal principal) {
        Document document = findByStorageKey(storageKey, principal);
        if (document.getFormat() != DocumentFormat.PDF) throw new BadRequestException("OCR доступен только для формата PDF");
        ocrJobService.start(document);
    }

    public DocumentStatus getDocumentStatus(String storageKey, Principal principal) {
        Optional<DocumentStatus> documentStatus = isAdmin(principal) ? repository.getDocumentStatus(storageKey) : repository.getDocumentStatus(storageKey, principal.id());
        if (documentStatus.isEmpty()) throw new DocumentNotFoundException("Документ не найден");
        return documentStatus.get();
    }

    private DocumentTextDTO extractDocumentText(String key, Principal principal, boolean ocrRequired) {
        Document document = findByStorageKey(key, principal);
        String cached = document.getDocumentText();
        boolean hasText = cached != null && !cached.isBlank();

        if (ocrRequired) {
            if (document.getStatus() == DocumentStatus.PROCESSING)
                throw new BadRequestException("Идёт распознавание, подождите");
            if (document.getTextSource() != TextSource.OCR || !hasText)
                throw new BadRequestException("OCR ещё не выполнен: сначала запустите распознавание");
            return new DocumentTextDTO(cached, document.getTextSource());
        }
        if (hasText) return new DocumentTextDTO(cached, document.getTextSource());
        String text = getTextExtractor(document.getFormat()).extract(storage.read(key));
        repository.updateDocumentText(document.getStorageKey(), text, TextSource.LAYER);
        return new DocumentTextDTO(text, TextSource.LAYER);
    }

    private TextExtractor getTextExtractor(DocumentFormat format) {
        if (format == null) {
            throw new ServerException("Ошибка получения экстрактора текста");
        }

        return switch (format) {
            case DOCX -> new DocxExtractor();
            case PDF ->  new PdfExtractor();
            case TXT -> new TxtExtractor(documentCharset);
            default -> throw new ServerException("Реализация экстрактора для данного типа файлов не найдена");
        };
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
