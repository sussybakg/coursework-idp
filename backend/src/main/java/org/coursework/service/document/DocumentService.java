package org.coursework.service.document;

import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.access.NoPermissionException;
import org.coursework.exception.access.NotAuthorizedException;
import org.coursework.exception.document.DocumentNotFoundException;
import org.coursework.exception.document.StorageException;
import org.coursework.exception.request.BadRequestException;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentStatusDTO;
import org.coursework.model.dto.document.DocumentContent;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.user.Role;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;

@Log4j2
public class DocumentService {
	private final DocumentRepository repository;
	private final DocumentStorage storage;
	private final DocumentMapper mapper;
	private final OcrJobService ocrJobService;

	public DocumentService(@NonNull DocumentRepository repository, @NonNull DocumentStorage storage, @NonNull DocumentMapper mapper,
	    @NonNull OcrJobService ocrJobService) {
		this.repository = repository;
		this.storage = storage;
		this.mapper = mapper;
		this.ocrJobService = ocrJobService;
	}

	public DocumentDTO upload(Principal principal, String originalFilename, String sha256, byte[] content) {
		synchronized (storage) {
			String storageKey = storage.save(content);
			NewDocument data = new NewDocument(principal.id(), originalFilename, content.length, sha256.strip().toLowerCase(java.util.Locale.ROOT), storageKey);
			Document saved;
			try {
				saved = repository.upload(data);
			} catch (RuntimeException e) {
				try {
					storage.delete(storageKey);
				} catch (StorageException cleanupFailure) {
					e.addSuppressed(cleanupFailure);
				}
				throw e;
			}
			return mapper.toDto(saved);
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
		List<Document> documents = canViewAll(principal) ? repository.findAll() : repository.findAll(principal.id());
		return documents.stream().map(mapper::toDto).toList();
	}

	public List<DocumentDTO> findDuplicates(Principal principal) {
		List<Document> documents = canViewAll(principal) ? repository.findDuplicates() : repository.findDuplicates(principal.id());
		return documents.stream().map(mapper::toDto).toList();
	}

	public Document findByStorageKey(String storageKey, Principal principal) {
		Document document = repository.findByStorageKey(storageKey).orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
		if (!hasAccess(document, principal))
			throw new NoPermissionException("Недостаточно прав для получения документа");
		return document;
	}

	public DocumentContent findByStorageKeyWithContent(String storageKey, Principal principal) {
		Document document = findByStorageKey(storageKey, principal);
		return new DocumentContent(document, storage.read(document.getStorageKey()));
	}

	public DocumentStatusDTO getDocumentStatus(String storageKey, Principal principal) {
		return (canViewAll(principal) ? repository.getDocumentStatus(storageKey) : repository.getDocumentStatus(storageKey, principal.id()))
		    .orElseThrow(() -> new DocumentNotFoundException("Документ не найден"));
	}

	public void startOcr(String storageKey, Principal principal) {
		Document document = findByStorageKey(storageKey, principal);
		if (document.getFormat() != DocumentFormat.PDF && !document.getFormat().isImage())
			throw new BadRequestException("OCR доступен для PDF, JPG и PNG");
		ocrJobService.start(document);
	}

	private boolean hasAccess(Document document, Principal principal) {
		return canViewAll(principal) || principal.id() == document.getOwner().getId();
	}

	private boolean canViewAll(Principal principal) {
		return isAdmin(principal) || principal.role() == Role.SUPERVISOR;
	}

	private boolean isAdmin(Principal principal) {
		if (principal == null)
			throw new NotAuthorizedException("Пользователь не авторизован");
		return principal.role() == Role.ADMIN;
	}
}
