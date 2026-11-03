package org.coursework.document.service;

import org.coursework.document.util.DocumentMapper;
import org.coursework.document.dto.DocumentContent;
import org.coursework.document.dto.DocumentDTO;
import org.coursework.document.dto.NewDocument;
import org.coursework.document.entity.Document;
import org.coursework.document.enums.DocumentFormat;
import org.coursework.document.repository.DocumentRepository;
import org.coursework.document.repository.DocumentStorage;
import org.coursework.exception.DocumentNotFoundException;

import java.util.List;

public class DocumentService {
    private final DocumentRepository repository;
    private final DocumentStorage storage;
    private final DocumentMapper mapper;

    public DocumentService(DocumentRepository repository, DocumentStorage storage, DocumentMapper mapper) {
        this.repository = repository;
        this.storage = storage;
        this.mapper = mapper;
    }

    public DocumentDTO upload(long ownerId, String originalFilename, String sha256, DocumentFormat format, byte[] content) {
        String storageKey = storage.save(content);
        NewDocument data = new NewDocument(ownerId,
                originalFilename,
                format,
                content.length,
                sha256,
                storageKey);

        return mapper.toDto(repository.upload(data));
    }

    public void delete(String storageKey) {
        storage.delete(storageKey);
        repository.deleteByStorageKey(storageKey);
    }

    public List<DocumentDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    public DocumentContent findByStorageKey(String storageKey) {
        Document doc = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
        return new DocumentContent(doc, storage.read(doc.getStorageKey()));
    }

    public List<DocumentDTO> findDuplicates(){
        return repository.findDuplicates().stream().map(mapper::toDto).toList();
    }
}
