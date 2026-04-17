package ru.artwell.backend.document.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.artwell.backend.document.model.DocumentVersionEntity;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersionEntity, Long> {

    Optional<DocumentVersionEntity> findFirstByDocumentIdOrderByVersionNumberDesc(Long documentId);

    List<DocumentVersionEntity> findByDocumentIdOrderByVersionNumberDesc(Long documentId);
}
