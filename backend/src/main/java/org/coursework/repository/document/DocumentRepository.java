package org.coursework.repository.document;

import java.util.List;
import java.util.Optional;
import org.coursework.model.dto.document.DocumentStatusDTO;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.analysis.fields.ExtractedField;

public interface DocumentRepository {
	Document upload(NewDocument document);

	default void updateDocumentText(String storageKey, String documentText, TextSource source) {
		updateDocumentText(storageKey, documentText, source, false);
	}

	void updateDocumentText(String storageKey, String documentText, TextSource source, boolean refreshText);

	Optional<DocumentTextDTO> findText(String storageKey);

	Optional<List<ExtractedField>> findFields(String storageKey, String basedOnText);

	void saveFields(String storageKey, String basedOnText, List<ExtractedField> fields);

	void updateDocumentType(String storageKey, String basedOnText, DocumentType documentType);

	void updateStatus(String storageKey, DocumentStatus documentStatus);

	boolean deleteByStorageKey(String storageKey, long ownerId);

	boolean deleteByStorageKey(String storageKey);

	List<String> findAllStorageKeys();

	List<Document> findAll();

	List<Document> findAll(long ownerId);

	Optional<Document> findByStorageKey(String storageKey);

	List<Document> findDuplicates();

	List<Document> findDuplicates(long ownerId);

	Optional<DocumentStatusDTO> getDocumentStatus(String storageKey);

	Optional<DocumentStatusDTO> getDocumentStatus(String storageKey, long ownerId);

	void resetInterruptedProcessing();
}
