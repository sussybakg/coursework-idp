package org.coursework.model.dto.audit;

public record AuditLogDTO(long id, String username, String operation, String target, boolean success, String message, String createdAt) {
}
