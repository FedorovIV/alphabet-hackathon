package ru.artwell.backend.audit.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.artwell.backend.audit.model.AuditLogEntity;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long> {

    List<AuditLogEntity> findTop20ByOrderByEventTimeDesc();
}
