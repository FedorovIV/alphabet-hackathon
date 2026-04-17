package ru.artwell.backend.audit.api;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        String eventType,
        String username,
        Long documentId,
        Long documentVersionId,
        String details,
        LocalDateTime eventTime) {
}
