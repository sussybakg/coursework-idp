package org.coursework.repository.report;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.coursework.exception.ServerException;
import org.coursework.exception.request.NullParametersException;
import org.coursework.exception.system.RepositoryException;
import org.coursework.model.dto.report.NewReport;
import org.coursework.model.entity.document.Report;
import org.coursework.model.entity.user.User;
import org.hibernate.SessionFactory;

public class HibernateReportRepository implements ReportRepository {
	private final SessionFactory sessionFactory;

	public HibernateReportRepository(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	@Override
	public Report save(NewReport data) {
		if (data == null) {
			throw new NullParametersException("Сохраняемый отчёт null");
		}
		try {
			Report[] result = new Report[1];
			sessionFactory.inTransaction(session -> {
				User owner = session.getReference(User.class, data.ownerId());
				Report report = new Report(owner, data.sourceFilename(), data.storageKey(), data.sizeBytes(), Instant.now());
				session.persist(report);
				session.flush();
				result[0] = report;
			});
			return result[0];
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка сохранения отчёта", e);
		}
	}

	@Override
	public List<String> findAllStorageKeys() {
		return sessionFactory.fromTransaction(session -> session.createSelectionQuery("select r.storageKey from Report r", String.class).list());
	}

	@Override
	public List<Report> findAll(long ownerId) {
		try {
			return sessionFactory
			    .fromTransaction(session -> session.createSelectionQuery("from Report r where r.owner.id = :ownerId order by r.createdAt desc", Report.class)
			        .setParameter("ownerId", ownerId).list());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения списка отчётов", e);
		}
	}

	@Override
	public Optional<Report> findById(long id, long ownerId) {
		try {
			return sessionFactory
			    .fromTransaction(session -> session.createSelectionQuery("from Report r where r.id = :id and r.owner.id = :ownerId", Report.class)
			        .setParameter("id", id).setParameter("ownerId", ownerId).uniqueResultOptional());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения отчёта", e);
		}
	}

	@Override
	public Optional<String> delete(long id, long ownerId) {
		try {
			return sessionFactory.fromTransaction(session -> {
				Optional<Report> report = session.createSelectionQuery("from Report r where r.id = :id and r.owner.id = :ownerId", Report.class)
				    .setParameter("id", id).setParameter("ownerId", ownerId).uniqueResultOptional();
				report.ifPresent(session::remove);
				return report.map(Report::getStorageKey);
			});
		} catch (Exception e) {
			throw new RepositoryException("Ошибка удаления отчёта", e);
		}
	}
}
