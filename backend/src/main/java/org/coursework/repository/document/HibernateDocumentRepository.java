package org.coursework.repository.document;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.coursework.exception.DocumentAlreadyExistsException;
import org.coursework.exception.NullParametersException;
import org.coursework.exception.RepositoryException;
import org.coursework.exception.ServerException;
import org.coursework.model.dto.document.NewDocument;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;

public class HibernateDocumentRepository implements DocumentRepository {
	private final SessionFactory sessionFactory;

	public HibernateDocumentRepository(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;

        init();
	}

	@Override
	public Document upload(NewDocument data) {
		if (data == null) {
			throw new NullParametersException("Загружаемый документ null");
		}

		try {
			Document[] result = new Document[1];
			sessionFactory.inTransaction(session -> {
				User owner = session.getReference(User.class, data.ownerId());
				Document doc = new Document(owner, data.originalFilename(), data.format(), data.sizeBytes(), data.sha256(), data
				    .storageKey(), DocumentStatus.UPLOADED, Instant.now(), data.documentText(), DocumentType.UNKNOWN, null);

				session.persist(doc);
				session.flush();
				result[0] = doc;
			});
			return result[0];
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
	public void updateDocumentText(String storageKey, String documentText, TextSource textSource) {
        sessionFactory.fromTransaction(session -> session
                .createMutationQuery("update Document d set d.documentText = :documentText, status = :newStatus, textSource = :textSource where storageKey = :storageKey")
                .setParameter("documentText", documentText)
                .setParameter("newStatus", DocumentStatus.PROCESSED)
                .setParameter("textSource", textSource)
                .setParameter("storageKey", storageKey)
                .executeUpdate());
    }

    @Override
    public void updateDocumentType(String storageKey, DocumentType docType) {
        sessionFactory.fromTransaction(session -> session
                .createMutationQuery("update Document d set d.docType = :docType where storageKey = :storageKey")
                .setParameter("docType", docType)
                .setParameter("storageKey", storageKey)
                .executeUpdate());
    }

    @Override
    public void updateStatus(String storageKey, DocumentStatus status) {
        sessionFactory.fromTransaction(session -> session
                .createMutationQuery("update Document d set d.status = :status where storageKey = :storageKey")
                .setParameter("status", status)
                .setParameter("storageKey", storageKey)
                .executeUpdate());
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
			return sessionFactory.fromTransaction(session -> session.createMutationQuery("delete from Document where storageKey = :storageKey")
			    .setParameter("storageKey", storageKey).executeUpdate()) > 0;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка удаления документа с storageKey = " + storageKey, e);
		}
	}

    @Override
    public List<String> findAllStorageKeys() {
        try {
            return sessionFactory.fromTransaction(session ->
                    session.createSelectionQuery("select d.storageKey from Document d", String.class).list());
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
			return sessionFactory.fromTransaction(session -> session
                    .createSelectionQuery("from Document where storageKey = :storageKey", Document.class)
			        .setParameter("storageKey", storageKey)
                    .uniqueResultOptional());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения документа с storageKey = " + storageKey, e);
		}
	}

	@Override
	public List<Document> findDuplicates() {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("""
			    FROM Document d
			    WHERE d.sha256 IN (
			    	SELECT d2.sha256
			    	FROM Document d2
			    	GROUP BY d2.sha256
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
			    AND d.sha256 IN (
			    	SELECT d2.sha256
			    	FROM Document d2
			    	WHERE d2.owner.id = :ownerId
			    	GROUP BY d2.sha256
			    	HAVING COUNT(d2) > 1
			    )""", Document.class).setParameter("ownerId", ownerId).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения дубликатов документов", e);
		}
	}

    @Override
    public Optional<DocumentStatus> getDocumentStatus(String storageKey) {
        if (storageKey == null) {
            return Optional.empty();
        }
        try {
            return sessionFactory.fromTransaction(session -> session
                    .createSelectionQuery("select d.status from Document d where d.storageKey = :storageKey", DocumentStatus.class)
                    .setParameter("storageKey", storageKey)
                    .uniqueResultOptional()
            );
        } catch (Exception e) {
            throw new RepositoryException("Ошибка получения статуса документа", e);
        }
    }

    @Override
    public Optional<DocumentStatus> getDocumentStatus(String storageKey, long ownerId) {
        if (storageKey == null) {
            return Optional.empty();
        }
        try {
            return sessionFactory.fromTransaction(session -> session
                    .createSelectionQuery("select d.status from Document d where d.storageKey = :storageKey and d.owner.id = :ownerId", DocumentStatus.class)
                    .setParameter("storageKey", storageKey)
                    .setParameter("ownerId", ownerId)
                    .uniqueResultOptional()
            );
        } catch (Exception e) {
            throw new RepositoryException("Ошибка получения статуса документа", e);
        }
    }

    public void init(){
        try {
            sessionFactory.inTransaction(session -> {
                session.createMutationQuery("update Document set status = :failed where status = :processing")
                        .setParameter("failed", DocumentStatus.FAILED)
                        .setParameter("processing", DocumentStatus.PROCESSING)
                        .executeUpdate();
            });
        } catch (Exception e) {
            throw new RepositoryException("Ошибка очистки зависших документов", e);
        }
    }
}
