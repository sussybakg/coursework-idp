package org.coursework.repository.report;

import java.util.List;
import java.util.Optional;
import org.coursework.model.dto.report.NewReport;
import org.coursework.model.entity.document.Report;

public interface ReportRepository {
	Report save(NewReport report);

	List<Report> findAll(long ownerId);

	List<String> findAllStorageKeys();

	Optional<Report> findById(long id, long ownerId);

	Optional<String> delete(long id, long ownerId);
}
