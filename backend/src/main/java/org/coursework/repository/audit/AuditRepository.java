package org.coursework.repository.audit;

import java.util.List;
import org.coursework.model.dto.audit.AuditLogDTO;
import org.coursework.model.dto.audit.AuditRecord;

public interface AuditRepository {
	void save(AuditRecord record);

	List<AuditLogDTO> findRecent(int limit);
}
