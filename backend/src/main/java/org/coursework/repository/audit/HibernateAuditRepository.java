package org.coursework.repository.audit;

import java.time.Instant;
import java.util.List;
import org.coursework.exception.system.RepositoryException;
import org.coursework.model.dto.audit.AuditLogDTO;
import org.coursework.model.dto.audit.AuditRecord;
import org.coursework.model.entity.audit.AuditLog;
import org.coursework.model.entity.user.User;
import org.hibernate.SessionFactory;

public class HibernateAuditRepository implements AuditRepository {
	private final SessionFactory sessionFactory;

	public HibernateAuditRepository(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	@Override
	public void save(AuditRecord record) {
		try {
			sessionFactory.inTransaction(session -> {
				User user = record.userId() == null ? null : session.getReference(User.class, record.userId());
				session.persist(new AuditLog(user, record.username(), record.operation(), record.target(), record.success(), record.message(), Instant.now()));
			});
		} catch (Exception e) {
			throw new RepositoryException("Ошибка записи в журнал аудита", e);
		}
	}

	@Override
	public List<AuditLogDTO> findRecent(int limit) {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("from AuditLog a order by a.id desc", AuditLog.class)
			    .setMaxResults(limit).list().stream().map(a -> new AuditLogDTO(a.getId(), a.getUsername(), a.getOperation(), a.getTarget(), a.isSuccess(), a
			        .getMessage(), a.getCreatedAt().toString()))
			    .toList());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка чтения журнала аудита", e);
		}
	}
}
