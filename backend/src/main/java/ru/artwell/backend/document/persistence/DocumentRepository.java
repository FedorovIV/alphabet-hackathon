package ru.artwell.backend.document.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.artwell.backend.document.model.DocumentEntity;

public interface DocumentRepository extends JpaRepository<DocumentEntity, Long> {

    Optional<DocumentEntity> findByDocumentNumber(String documentNumber);

    List<DocumentEntity> findAllByOrderByCreatedAtDesc();
}
