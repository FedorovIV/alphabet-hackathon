package ru.artwell.backend.audit.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.artwell.backend.audit.api.AuditLogResponse;
import ru.artwell.backend.audit.model.AuditEventType;
import ru.artwell.backend.audit.model.AuditLogEntity;
import ru.artwell.backend.audit.persistence.AuditLogRepository;
import ru.artwell.backend.document.model.DocumentEntity;
import ru.artwell.backend.document.model.DocumentVersionEntity;
import ru.artwell.backend.user.model.AppUserEntity;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(AuditEventType eventType, AppUserEntity user, DocumentEntity document,
                    DocumentVersionEntity version, String details) {
        AuditLogEntity auditLogEntity = new AuditLogEntity();
        auditLogEntity.setEventType(eventType);
        auditLogEntity.setUsername(user.getUsername());
        auditLogEntity.setDocumentId(document != null ? document.getId() : null);
        auditLogEntity.setDocumentVersionId(version != null ? version.getId() : null);
        auditLogEntity.setDetails(details);
        auditLogEntity.setEventTime(LocalDateTime.now());
        auditLogRepository.save(auditLogEntity);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> recentEvents() {
        return auditLogRepository.findTop20ByOrderByEventTimeDesc().stream()
                .map(auditLog -> new AuditLogResponse(
                        auditLog.getId(),
                        auditLog.getEventType().name(),
                        auditLog.getUsername(),
                        auditLog.getDocumentId(),
                        auditLog.getDocumentVersionId(),
                        auditLog.getDetails(),
                        auditLog.getEventTime()))
                .toList();
    }
}
