package org.coursework.model.dto.audit;

public record AuditRecord(Long userId, String username, String operation, String target, boolean success, String message) {
}
