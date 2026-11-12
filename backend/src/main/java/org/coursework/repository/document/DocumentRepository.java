package org.coursework.repository.document;

import java.util.List;
import java.util.Optional;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.entity.document.Document;

public interface DocumentRepository {
	Document upload(NewDocument document);

	boolean updateDocumentText(long documentId, String documentText);

	boolean deleteByStorageKey(String storageKey, long ownerId);

	boolean deleteByStorageKey(String storageKey);

    List<String> findAllStorageKeys();

	List<Document> findAll();

	List<Document> findAll(long ownerId);

	Optional<Document> findByStorageKey(String storageKey);

	List<Document> findDuplicates();

	List<Document> findDuplicates(long ownerId);
}
