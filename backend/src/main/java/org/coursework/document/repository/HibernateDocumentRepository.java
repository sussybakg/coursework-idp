package org.coursework.document.repository;

import org.coursework.document.dto.NewDocument;
import org.coursework.document.entity.Document;
import org.coursework.document.enums.DocumentStatus;
import org.coursework.document.enums.DocumentType;
import org.coursework.exception.DocumentAlreadyExistsException;
import org.coursework.exception.NullParametersException;
import org.coursework.exception.RepositoryException;
import org.coursework.user.entity.User;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class HibernateDocumentRepository implements DocumentRepository {
    private final SessionFactory sessionFactory;

    public HibernateDocumentRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Document upload(NewDocument data) {
        if(data == null) {
            throw new NullParametersException("Загружаемый документ null");
        }

        try {
            Document[] result = new Document[1];
            sessionFactory.inTransaction(session -> {
                User owner = session.getReference(User.class, data.ownerId());
                Document doc = new Document(owner, data.originalFilename(), data.format(), data.sizeBytes(),
                        data.sha256(), data.storageKey(), DocumentStatus.UPLOADED, Instant.now(), data.documentText(), DocumentType.UNKNOWN, null);

                session.persist(doc);
                session.flush();
                result[0] = doc;
            });
            return result[0];
        } catch (ConstraintViolationException e) {
            switch(e.getKind()) {
                case NOT_NULL -> throw new NullParametersException("Отсутствуют необходимые поля", e);
                case UNIQUE -> throw new DocumentAlreadyExistsException("Документ с таким storage key уже существует", e);
                default -> throw new RepositoryException("Ошибка сохранения документа", e);
            }
        } catch (Exception e) {
            throw new RepositoryException("Ошибка сохранения документа", e);
        }
    }

    @Override
    public boolean updateDocumentText(long documentId, String documentText) {
        return sessionFactory.fromTransaction(session ->
            session.createMutationQuery("update Document d set d.documentText = :documentText, status = :newStatus where id = :id")
                    .setParameter("documentText", documentText)
                    .setParameter("newStatus", DocumentStatus.PROCESSED)
                    .setParameter("id", documentId)
                    .executeUpdate()) > 0;
    }

    @Override
    public boolean deleteByStorageKey(String storageKey, long ownerId) {
        try {
            return sessionFactory.fromTransaction(session ->
                    session.createMutationQuery(
                                    "delete from Document d where d.storageKey = :key and d.owner.id = :ownerId")
                            .setParameter("key", storageKey)
                            .setParameter("ownerId", ownerId)
                            .executeUpdate()) > 0;
        } catch (Exception e) {
            throw new RepositoryException("Ошибка удаления документа с storageKey = " + storageKey, e);
        }
    }

    @Override
    public boolean deleteByStorageKey(String storageKey) {
        try {
            return sessionFactory.fromTransaction(session ->
                session.createMutationQuery("delete from Document where storageKey = :storageKey")
                        .setParameter("storageKey", storageKey)
                        .executeUpdate()) > 0;
        } catch (Exception e) {
            throw new RepositoryException("Ошибка удаления документа с storageKey = " + storageKey, e);
        }
    }

    @Override
    public List<Document> findAll(){
        try {
            return sessionFactory.fromTransaction(session ->
                    session.createSelectionQuery("from Document", Document.class)
                            .list());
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
            return sessionFactory.fromTransaction(session ->
                    session.createSelectionQuery("from Document where storageKey = :storageKey", Document.class)
                            .setParameter("storageKey", storageKey)
                            .uniqueResultOptional());
        } catch (Exception e) {
            throw new RepositoryException("Ошибка получения документа с storageKey = " + storageKey, e);
        }
    }

    @Override
    public List<Document> findDuplicates() {
        try{
            return sessionFactory.fromTransaction(session ->
                    session.createSelectionQuery("""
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
}
