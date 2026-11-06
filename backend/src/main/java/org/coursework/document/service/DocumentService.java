package org.coursework.document.service;

import lombok.extern.log4j.Log4j2;
import org.coursework.document.mapper.DocumentMapper;
import org.coursework.document.dto.DocumentContent;
import org.coursework.document.dto.DocumentDTO;
import org.coursework.document.dto.NewDocument;
import org.coursework.document.entity.Document;
import org.coursework.document.enums.DocumentFormat;
import org.coursework.document.processing.analysis.*;
import org.coursework.document.processing.extractors.DocxExtractor;
import org.coursework.document.processing.extractors.PdfExtractor;
import org.coursework.document.processing.extractors.TextExtractor;
import org.coursework.document.processing.extractors.TxtExtractor;
import org.coursework.document.repository.DocumentRepository;
import org.coursework.document.storage.DocumentStorage;
import org.coursework.exception.DocumentNotFoundException;
import org.coursework.exception.RepositoryException;
import org.coursework.exception.StorageException;
import org.coursework.exception.UserNotFoundException;
import org.coursework.user.dto.Principal;
import org.coursework.user.enums.Role;

import java.nio.charset.Charset;
import java.util.List;

@Log4j2
public class DocumentService {
    private final DocumentRepository repository;
    private final DocumentStorage storage;
    private final DocumentMapper mapper;
    private final FieldExtractor fieldExtractor;
    private final Classifier classifier;
    private final Charset documentCharset;

    public DocumentService(DocumentRepository repository, DocumentStorage storage, DocumentMapper mapper, FieldExtractor fieldExtractor, Classifier classifier, Charset documentCharset) {
        this.repository = repository;
        this.storage = storage;
        this.mapper = mapper;
        this.fieldExtractor = fieldExtractor;
        this.classifier = classifier;
        this.documentCharset = documentCharset;
    }

    public DocumentDTO upload(long ownerId, String originalFilename, String sha256, DocumentFormat format, byte[] content) {
        String storageKey = storage.save(content);
        TextExtractor extractor = getTextExtractor(format);
        String documentText = extractor.extract(content);

        NewDocument data = new NewDocument(ownerId,
                originalFilename,
                format,
                content.length,
                sha256,
                storageKey,
                documentText);

        return mapper.toDto(repository.upload(data));
    }

    public void delete(String storageKey, Principal principal) {
        if(principal == null) throw new UserNotFoundException("Пользователь не авторизован");
        boolean deleted = principal.role().equals(Role.ADMIN) ? repository.deleteByStorageKey(storageKey) : repository.deleteByStorageKey(storageKey, principal.id());
        if (!deleted) throw new DocumentNotFoundException("Документ с storageKey = " + storageKey + " не удален");
        try {
            storage.delete(storageKey);
        } catch (StorageException e) {
            log.warn("Файл-сирота: {}", storageKey, e);
        }
    }

    public List<DocumentDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    public Document findByStorageKey(String storageKey) {
        return repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
    }

    public DocumentContent findByStorageKeyWithContent(String storageKey) {
        Document doc = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
        return new DocumentContent(doc, storage.read(doc.getStorageKey()));
    }

    public List<DocumentDTO> findDuplicates(){
        return repository.findDuplicates().stream().map(mapper::toDto).toList();
    }

    public List<ExtractedField> extractFields(String storageKey) {
        Document document = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
        String documentText;
        if (document.getDocumentText() == null || document.getDocumentText().isEmpty()) {
            documentText = getTextExtractor(document.getFormat()).extract(storage.read(document.getStorageKey()));
            repository.updateDocumentText(document.getId(), documentText);
        } else {
            documentText = document.getDocumentText();
        }
        return fieldExtractor.extract(documentText);
    }

    public Classification classifyDocument(String storageKey) {
        Document document = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
        String documentText;
        if (document.getDocumentText() == null || document.getDocumentText().isEmpty()) {
            documentText = getTextExtractor(document.getFormat()).extract(storage.read(document.getStorageKey()));
            repository.updateDocumentText(document.getId(), documentText);
        } else {
            documentText = document.getDocumentText();
        }
        List<ExtractedField> extractedFields = fieldExtractor.extract(documentText);
        return classifier.classify(documentText, extractedFields);
    }

    public TextExtractor getTextExtractor(DocumentFormat format) {
        if(format == null) {
            throw new RepositoryException("Ошибка получения экстрактора текста");
        }

        return switch (format) {
            case DOCX -> new DocxExtractor();
            case PDF -> new PdfExtractor();
            case TXT -> new TxtExtractor(documentCharset);
            default -> throw new RepositoryException("Реализация экстрактора для данного типа файлов не найдена");
        };
    }

}
