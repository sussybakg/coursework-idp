package org.coursework.repository.document;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.coursework.exception.ServerException;
import org.coursework.exception.document.DocumentAlreadyExistsException;
import org.coursework.exception.request.BadRequestException;
import org.coursework.exception.request.NullParametersException;
import org.coursework.exception.system.RepositoryException;
import org.coursework.model.dto.document.DocumentStatusDTO;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.DocumentText;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.document.ExtractedFieldEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.analysis.fields.ExtractedField;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;

public class HibernateDocumentRepository implements DocumentRepository {
	private static final String STATUS_QUERY = """
	    select d.status, t.source, case when d.status = :processed and t.source = :ocr then t.content else null end
	    from Document d left join DocumentText t on t.document = d
	    where d.storageKey = :storageKey
	    """;

	private final SessionFactory sessionFactory;

	public HibernateDocumentRepository(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	@Override
	public Document upload(NewDocument data) {
		if (data == null) {
			throw new NullParametersException("Загружаемый документ null");
		}

		try {
			return sessionFactory.fromTransaction(session -> {
				User owner = session.getReference(User.class, data.ownerId());
				Document doc = new Document(owner, data.originalFilename(), data.sizeBytes(), data.sha256(), data.storageKey(), DocumentStatus.UPLOADED, Instant
				    .now(), findType(session, DocumentType.UNKNOWN));

				session.persist(doc);
				session.flush();
				return doc;
			});
		} catch (ConstraintViolationException e) {
			switch (e.getKind()) {
				case NOT_NULL -> throw new NullParametersException("Отсутствуют необходимые поля", e);
				case UNIQUE -> throw new DocumentAlreadyExistsException("Документ с таким storage key уже существует", e);
				default -> throw new RepositoryException("Ошибка сохранения документа", e);
			}
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка сохранения документа", e);
		}
	}

	@Override
	public void updateDocumentText(String storageKey, String documentText, TextSource textSource, boolean refreshText) {
		try {
			sessionFactory.inTransaction(session -> {
				Document document = lockByStorageKey(session, storageKey);
				if (document == null) {
					throw new BadRequestException("Документ удалён");
				}
				String content = documentText == null ? "" : documentText;
				if (textSource == TextSource.OCR && content.isBlank())
					throw new BadRequestException("Текст не распознан");
				DocumentText stored = findStoredText(session, document);
				if (textSource == TextSource.LAYER) {
					if (document.getStatus() == DocumentStatus.PROCESSING) {
						throw new BadRequestException("Идёт распознавание, подождите");
					}
					if (!refreshText && stored != null && stored.getSource() == TextSource.OCR)
						throw new BadRequestException("Текст документа изменился, повторите операцию");
				}
				if (stored == null) {
					session.persist(new DocumentText(document, content, textSource));
				} else {
					stored.replace(content, textSource);
				}
				session.createMutationQuery("delete from ExtractedFieldEntity f where f.document = :document").setParameter("document", document)
				    .executeUpdate();
				session.createMutationQuery("update Document d set d.status = :status, d.docTypeEntity = :type where d = :document")
				    .setParameter("status", DocumentStatus.PROCESSED).setParameter("type", findType(session, DocumentType.UNKNOWN))
				    .setParameter("document", document).executeUpdate();
			});
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка сохранения текста документа", e);
		}
	}

	@Override
	public Optional<DocumentTextDTO> findText(String storageKey) {
		if (storageKey == null) {
			return Optional.empty();
		}
		try {
			return sessionFactory
			    .fromTransaction(session -> session.createSelectionQuery("from DocumentText t where t.document.storageKey = :storageKey", DocumentText.class)
			        .setParameter("storageKey", storageKey).uniqueResultOptional().map(t -> new DocumentTextDTO(t.getContent(), t.getSource())));
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения текста документа", e);
		}
	}

	@Override
	public Optional<List<ExtractedField>> findFields(String storageKey, String basedOnText) {
		if (storageKey == null) {
			return Optional.empty();
		}
		try {
			return sessionFactory.fromTransaction(session -> {
				Document document = lockByStorageKey(session, storageKey);
				DocumentText stored = requireCurrentText(session, document, basedOnText);
				boolean extracted = stored.isFieldsExtracted();
				if (!extracted) {
					return Optional.<List<ExtractedField>>empty();
				}
				List<ExtractedField> fields = session
				    .createSelectionQuery("from ExtractedFieldEntity f where f.document.storageKey = :storageKey order by f.sortOrder",
				        ExtractedFieldEntity.class)
				    .setParameter("storageKey", storageKey).list().stream().map(f -> new ExtractedField(f.getFieldType(), f.getValue(), f.getLabel())).toList();
				return Optional.of(fields);
			});
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения извлечённых полей", e);
		}
	}

	@Override
	public void saveFields(String storageKey, String basedOnText, List<ExtractedField> fields) {
		try {
			sessionFactory.inTransaction(session -> {
				Document document = lockByStorageKey(session, storageKey);
				DocumentText stored = requireCurrentText(session, document, basedOnText);
				session.createMutationQuery("delete from ExtractedFieldEntity f where f.document = :document").setParameter("document", document)
				    .executeUpdate();
				int position = 0;
				for (ExtractedField field : fields) {
					String label = field.label() == null ? "" : field.label();
					session.persist(new ExtractedFieldEntity(document, field.type(), field.value(), label, position++));
				}
				stored.markFieldsExtracted();
			});
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка сохранения извлечённых полей", e);
		}
	}

	@Override
	public void updateDocumentType(String storageKey, String basedOnText, DocumentType docType) {
		try {
			sessionFactory.inTransaction(session -> {
				Document document = lockByStorageKey(session, storageKey);
				requireCurrentText(session, document, basedOnText);
				session.createMutationQuery("update Document d set d.docTypeEntity = :type where d.storageKey = :storageKey")
				    .setParameter("type", findType(session, docType)).setParameter("storageKey", storageKey).executeUpdate();
			});
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка сохранения типа документа", e);
		}
	}

	private static DocumentText requireCurrentText(Session session, Document document, String basedOnText) {
		if (document == null || document.getStatus() == DocumentStatus.PROCESSING)
			throw new BadRequestException("Документ удалён или обрабатывается, повторите операцию");
		DocumentText stored = findStoredText(session, document);
		if (stored == null || !stored.getContent().equals(basedOnText))
			throw new BadRequestException("Текст документа изменился, повторите анализ");
		return stored;
	}

	private static Document lockByStorageKey(Session session, String storageKey) {
		return session.createSelectionQuery("from Document d where d.storageKey = :storageKey", Document.class).setParameter("storageKey", storageKey)
		    .setLockMode(LockModeType.PESSIMISTIC_WRITE).uniqueResultOptional().orElse(null);
	}

	private static DocumentText findStoredText(Session session, Document document) {
		return session.createSelectionQuery("from DocumentText t where t.document = :document", DocumentText.class).setParameter("document", document)
		    .uniqueResultOptional().orElse(null);
	}

	private static DocumentTypeEntity findType(Session session, DocumentType type) {
		return session.createSelectionQuery("from DocumentTypeEntity t where t.code = :code", DocumentTypeEntity.class).setParameter("code", type.name())
		    .uniqueResultOptional().orElseThrow(() -> new RepositoryException("Тип документа не найден в справочнике: " + type));
	}

	@Override
	public void updateStatus(String storageKey, DocumentStatus status) {
		sessionFactory.fromTransaction(session -> session.createMutationQuery("update Document d set d.status = :status where d.storageKey = :storageKey")
		    .setParameter("status", status).setParameter("storageKey", storageKey).executeUpdate());
	}

	@Override
	public boolean deleteByStorageKey(String storageKey, long ownerId) {
		try {
			return sessionFactory
			    .fromTransaction(session -> session.createMutationQuery("delete from Document d where d.storageKey = :key and d.owner.id = :ownerId")
			        .setParameter("key", storageKey).setParameter("ownerId", ownerId).executeUpdate()) > 0;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка удаления документа с storageKey = " + storageKey, e);
		}
	}

	@Override
	public boolean deleteByStorageKey(String storageKey) {
		try {
			return sessionFactory.fromTransaction(session -> session.createMutationQuery("delete from Document d where d.storageKey = :storageKey")
			    .setParameter("storageKey", storageKey).executeUpdate()) > 0;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка удаления документа с storageKey = " + storageKey, e);
		}
	}

	@Override
	public List<String> findAllStorageKeys() {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("select d.storageKey from Document d", String.class).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения списка storageKey", e);
		}
	}

	@Override
	public List<Document> findAll() {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("from Document", Document.class).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения списка документов", e);
		}
	}

	@Override
	public List<Document> findAll(long ownerId) {
		try {
			return sessionFactory.fromTransaction(
			    session -> session.createSelectionQuery("from Document d where d.owner.id = :ownerId", Document.class).setParameter("ownerId", ownerId).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения списка документов", e);
		}
	}

	@Override
	public Optional<Document> findByStorageKey(String storageKey) {
		if (storageKey == null) {
			return Optional.empty();
		}
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("from Document d where d.storageKey = :storageKey", Document.class)
			    .setParameter("storageKey", storageKey).uniqueResultOptional());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения документа с storageKey = " + storageKey, e);
		}
	}

	@Override
	public List<Document> findDuplicates() {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("""
			    FROM Document d
			    WHERE lower(d.sha256) IN (
			        SELECT lower(d2.sha256)
			    	FROM Document d2
			        GROUP BY lower(d2.sha256)
			    	HAVING COUNT(d2) > 1
			    )""", Document.class).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения дубликатов документов", e);
		}
	}

	@Override
	public List<Document> findDuplicates(long ownerId) {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("""
			    FROM Document d
			    WHERE d.owner.id = :ownerId
			    AND lower(d.sha256) IN (
			        SELECT lower(d2.sha256)
			    	FROM Document d2
			    	WHERE d2.owner.id = :ownerId
			        GROUP BY lower(d2.sha256)
			    	HAVING COUNT(d2) > 1
			    )""", Document.class).setParameter("ownerId", ownerId).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения дубликатов документов", e);
		}
	}

	@Override
	public Optional<DocumentStatusDTO> getDocumentStatus(String storageKey) {
		if (storageKey == null) {
			return Optional.empty();
		}
		try {
			return sessionFactory.fromTransaction(
			    session -> session.createSelectionQuery(STATUS_QUERY, Object[].class).setParameter("storageKey", storageKey)
			        .setParameter("processed", DocumentStatus.PROCESSED).setParameter("ocr", TextSource.OCR).uniqueResultOptional().map(HibernateDocumentRepository::statusResult));
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения статуса документа", e);
		}
	}

	@Override
	public Optional<DocumentStatusDTO> getDocumentStatus(String storageKey, long ownerId) {
		if (storageKey == null) {
			return Optional.empty();
		}
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery(STATUS_QUERY + " and d.owner.id = :ownerId", Object[].class)
			    .setParameter("storageKey", storageKey).setParameter("ownerId", ownerId).setParameter("processed", DocumentStatus.PROCESSED)
			    .setParameter("ocr", TextSource.OCR).uniqueResultOptional().map(HibernateDocumentRepository::statusResult));
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения статуса документа", e);
		}
	}

	private static DocumentStatusDTO statusResult(Object[] row) {
		DocumentStatus status = (DocumentStatus) row[0];
		TextSource source = (TextSource) row[1];
		boolean ready = status == DocumentStatus.PROCESSED && source == TextSource.OCR
		    && row[2] instanceof String text && !text.isBlank();
		return new DocumentStatusDTO(status, source, ready);
	}

	@Override
	public void resetInterruptedProcessing() {
		try {
			sessionFactory.inTransaction(session -> session.createMutationQuery("update Document d set d.status = :failed where d.status = :processing")
			    .setParameter("failed", DocumentStatus.FAILED).setParameter("processing", DocumentStatus.PROCESSING).executeUpdate());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка очистки зависших документов", e);
		}
	}
}
