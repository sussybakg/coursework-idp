package org.coursework.repository.document;

import java.util.List;
import java.util.Optional;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;

public interface DocumentRepository {
	Document upload(NewDocument document);

	void updateDocumentText(String storageKey, String documentText, TextSource source);

    void updateDocumentType(String storageKey, DocumentType documentType);

    void updateStatus(String storageKey, DocumentStatus documentStatus);

	boolean deleteByStorageKey(String storageKey, long ownerId);

	boolean deleteByStorageKey(String storageKey);

    List<String> findAllStorageKeys();

	List<Document> findAll();

	List<Document> findAll(long ownerId);

	Optional<Document> findByStorageKey(String storageKey);

	List<Document> findDuplicates();

	List<Document> findDuplicates(long ownerId);

    Optional<DocumentStatus> getDocumentStatus(String storageKey);

    Optional<DocumentStatus> getDocumentStatus(String storageKey, long ownerId);

	void resetInterruptedProcessing();
}
