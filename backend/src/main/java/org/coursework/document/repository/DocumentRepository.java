package org.coursework.document.repository;

import org.coursework.document.dto.NewDocument;
import org.coursework.document.entity.Document;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    Document upload(NewDocument document);
    boolean updateDocumentText(long documentId, String documentText);
    boolean deleteByStorageKey(String storageKey, long ownerId);
    boolean deleteByStorageKey(String storageKey);
    List<Document> findAll();
    Optional<Document> findByStorageKey(String storageKey);
    List<Document> findDuplicates();
}
