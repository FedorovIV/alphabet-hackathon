package ru.artwell.backend.document.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ru.artwell.backend.document.model.DocumentVersionEntity;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersionEntity, Long> {

    Optional<DocumentVersionEntity> findFirstByDocumentIdOrderByVersionNumberDesc(Long documentId);

    List<DocumentVersionEntity> findByDocumentIdOrderByVersionNumberDesc(Long documentId);

    @Query("""
            select documentVersion
            from DocumentVersionEntity documentVersion
            join fetch documentVersion.uploadedBy
            where documentVersion.document.id in :documentIds
              and documentVersion.versionNumber = (
                  select max(innerDocumentVersion.versionNumber)
                  from DocumentVersionEntity innerDocumentVersion
                  where innerDocumentVersion.document.id = documentVersion.document.id
              )
            """)
    List<DocumentVersionEntity> findLatestVersionsByDocumentIds(@Param("documentIds") List<Long> documentIds);
}
