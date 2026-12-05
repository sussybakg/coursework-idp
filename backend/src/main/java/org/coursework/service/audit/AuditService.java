package org.coursework.service.audit;

import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.model.dto.audit.AuditLogDTO;
import org.coursework.model.dto.audit.AuditRecord;
import org.coursework.repository.audit.AuditRepository;

@Log4j2
public class AuditService {
	public static final int DEFAULT_LIMIT = 200;
	public static final int MAX_LIMIT = 1000;

	private final AuditRepository repository;

	public AuditService(@NonNull AuditRepository repository) {
		this.repository = repository;
	}

	public void record(AuditRecord record) {
		try {
			repository.save(record);
		} catch (RuntimeException e) {
			log.error("Не удалось записать событие аудита: {} {}", record.operation(), record.target(), e);
		}
	}

	public List<AuditLogDTO> recent(int limit) {
		return repository.findRecent(Math.max(1, Math.min(limit, MAX_LIMIT)));
	}
}
