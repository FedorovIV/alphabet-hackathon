package ru.artwell.backend.document.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ru.artwell.backend.audit.api.AuditLogResponse;
import ru.artwell.backend.audit.model.AuditEventType;
import ru.artwell.backend.audit.service.AuditService;
import ru.artwell.backend.common.api.BadRequestException;
import ru.artwell.backend.common.api.NotFoundException;
import ru.artwell.backend.document.api.DocumentDetailsResponse;
import ru.artwell.backend.document.api.DocumentSummaryResponse;
import ru.artwell.backend.document.api.DocumentVersionResponse;
import ru.artwell.backend.document.api.ParticipantResponse;
import ru.artwell.backend.document.api.UploadResponse;
import ru.artwell.backend.document.model.DocumentEntity;
import ru.artwell.backend.document.model.DocumentVersionEntity;
import ru.artwell.backend.document.model.ParsedConstructionDocument;
import ru.artwell.backend.document.model.ParticipantData;
import ru.artwell.backend.document.model.ValidationStatus;
import ru.artwell.backend.document.persistence.DocumentRepository;
import ru.artwell.backend.document.persistence.DocumentVersionRepository;
import ru.artwell.backend.document.service.validation.ValidationResult;
import ru.artwell.backend.storage.FileStorageService;
import ru.artwell.backend.storage.StoredFile;
import ru.artwell.backend.user.model.AppUserEntity;
import ru.artwell.backend.user.service.UserService;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final UserService userService;
    private final XmlValidationService xmlValidationService;
    private final ConstructionDocumentXmlParser constructionDocumentXmlParser;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentVersionRepository documentVersionRepository,
            UserService userService,
            XmlValidationService xmlValidationService,
            ConstructionDocumentXmlParser constructionDocumentXmlParser,
            FileStorageService fileStorageService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.documentRepository = documentRepository;
        this.documentVersionRepository = documentVersionRepository;
        this.userService = userService;
        this.xmlValidationService = xmlValidationService;
        this.constructionDocumentXmlParser = constructionDocumentXmlParser;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public UploadResponse upload(MultipartFile file, String usernameHeader, String roleHeader) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Нужно выбрать XML-файл для загрузки");
        }
        if (file.getOriginalFilename() == null || !file.getOriginalFilename().toLowerCase().endsWith(".xml")) {
            throw new BadRequestException("Поддерживаются только файлы с расширением .xml");
        }

        AppUserEntity user = userService.resolveUser(usernameHeader, roleHeader);
        byte[] xmlBytes;
        try {
            xmlBytes = file.getBytes();
        } catch (Exception exception) {
            throw new BadRequestException("Не удалось прочитать XML-файл");
        }

        ValidationResult validationResult = xmlValidationService.validate(xmlBytes);
        if (!validationResult.valid()) {
            auditService.log(AuditEventType.VALIDATION_FAILED, user, null, null, validationResult.message());
            throw new BadRequestException(validationResult.message());
        }

        ParsedConstructionDocument parsedDocument = constructionDocumentXmlParser.parse(xmlBytes);
        Optional<DocumentEntity> existingDocument = documentRepository.findByDocumentNumber(parsedDocument.documentNumber());
        boolean newVersion = existingDocument.isPresent();
        DocumentEntity document = existingDocument.orElseGet(() -> createDocument(parsedDocument, user));
        int nextVersionNumber = documentVersionRepository.findFirstByDocumentIdOrderByVersionNumberDesc(document.getId())
                .map(existing -> existing.getVersionNumber() + 1)
                .orElse(1);

        document.setDocumentType(parsedDocument.documentType());
        document.setObjectCode(parsedDocument.objectCode());
        document.setObjectName(parsedDocument.objectName());
        document.setLocation(parsedDocument.location());
        documentRepository.save(document);

        StoredFile storedFile = fileStorageService.save(file.getOriginalFilename(), xmlBytes,
                parsedDocument.documentNumber(), nextVersionNumber);

        DocumentVersionEntity versionEntity = new DocumentVersionEntity();
        versionEntity.setDocument(document);
        versionEntity.setVersionNumber(nextVersionNumber);
        versionEntity.setDocumentDate(parsedDocument.documentDate());
        versionEntity.setValidationStatus(ValidationStatus.VALID);
        versionEntity.setValidationMessage(validationResult.message());
        versionEntity.setObjectCode(parsedDocument.objectCode());
        versionEntity.setObjectName(parsedDocument.objectName());
        versionEntity.setLocation(parsedDocument.location());
        versionEntity.setParticipantsJson(toParticipantsJson(parsedDocument.participants()));
        versionEntity.setParticipantsCount(parsedDocument.participants().size());
        versionEntity.setOriginalFileName(storedFile.originalFileName());
        versionEntity.setStoredFileName(storedFile.storedFileName());
        versionEntity.setFilePath(storedFile.filePath());
        versionEntity.setUploadedBy(user);
        versionEntity.setUploadedAt(java.time.LocalDateTime.now());

        DocumentVersionEntity savedVersion = documentVersionRepository.save(versionEntity);
        auditService.log(newVersion ? AuditEventType.NEW_VERSION : AuditEventType.UPLOAD,
                user, document, savedVersion,
                "Загружен документ " + parsedDocument.documentNumber() + ", версия " + nextVersionNumber);

        return new UploadResponse(
                document.getId(),
                savedVersion.getId(),
                document.getDocumentNumber(),
                document.getDocumentType(),
                savedVersion.getVersionNumber(),
                savedVersion.getObjectName(),
                savedVersion.getDocumentDate(),
                savedVersion.getValidationStatus().name(),
                savedVersion.getValidationMessage());
    }

    @Transactional(readOnly = true)
    public List<DocumentSummaryResponse> listDocuments() {
        List<DocumentEntity> documents = documentRepository.findAll();
        if (documents.isEmpty()) {
            return List.of();
        }

        List<Long> documentIds = documents.stream()
                .map(DocumentEntity::getId)
                .toList();

        Map<Long, DocumentVersionEntity> latestVersionByDocumentId = new HashMap<>();
        for (DocumentVersionEntity latestVersion : documentVersionRepository.findLatestVersionsByDocumentIds(documentIds)) {
            latestVersionByDocumentId.put(latestVersion.getDocument().getId(), latestVersion);
        }

        return documents.stream()
                .map(document -> toSummaryResponse(document, latestVersionByDocumentId.get(document.getId())))
                .filter(java.util.Objects::nonNull)
                .sorted(java.util.Comparator.comparing(DocumentSummaryResponse::uploadedAt).reversed())
                .toList();
    }

    @Transactional
    public DocumentDetailsResponse getDocument(Long documentId, String usernameHeader, String roleHeader) {
        AppUserEntity user = userService.resolveUser(usernameHeader, roleHeader);
        DocumentEntity document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Документ не найден"));
        DocumentVersionEntity latestVersion = getLatestVersion(document.getId());
        auditService.log(AuditEventType.VIEW_DOCUMENT, user, document, latestVersion,
                "Просмотр карточки документа " + document.getDocumentNumber());
        return toDetailsResponse(document, latestVersion);
    }

    @Transactional(readOnly = true)
    public List<DocumentVersionResponse> getVersions(Long documentId) {
        documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Документ не найден"));
        return documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId).stream()
                .map(this::toVersionResponse)
                .toList();
    }

    @Transactional
    public VersionDownload downloadVersion(Long versionId, String usernameHeader, String roleHeader) {
        AppUserEntity user = userService.resolveUser(usernameHeader, roleHeader);
        DocumentVersionEntity versionEntity = documentVersionRepository.findById(versionId)
                .orElseThrow(() -> new NotFoundException("Версия документа не найдена"));
        auditService.log(AuditEventType.DOWNLOAD_FILE, user, versionEntity.getDocument(), versionEntity,
                "Скачан исходный XML " + versionEntity.getOriginalFileName());
        return new VersionDownload(
                fileStorageService.load(versionEntity.getFilePath()),
                versionEntity.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> recentAudit() {
        return auditService.recentEvents();
    }

    private DocumentEntity createDocument(ParsedConstructionDocument parsedDocument, AppUserEntity user) {
        DocumentEntity documentEntity = new DocumentEntity();
        documentEntity.setDocumentNumber(parsedDocument.documentNumber());
        documentEntity.setDocumentType(parsedDocument.documentType());
        documentEntity.setObjectCode(parsedDocument.objectCode());
        documentEntity.setObjectName(parsedDocument.objectName());
        documentEntity.setLocation(parsedDocument.location());
        documentEntity.setCreatedAt(java.time.LocalDateTime.now());
        documentEntity.setCreatedBy(user);
        return documentRepository.save(documentEntity);
    }

    private DocumentVersionEntity getLatestVersion(Long documentId) {
        return documentVersionRepository.findFirstByDocumentIdOrderByVersionNumberDesc(documentId)
                .orElseThrow(() -> new NotFoundException("У документа нет версий"));
    }

    private DocumentSummaryResponse toSummaryResponse(DocumentEntity document, DocumentVersionEntity latestVersion) {
        if (latestVersion == null) {
            return null;
        }

        return new DocumentSummaryResponse(
                document.getId(),
                document.getDocumentNumber(),
                document.getDocumentType(),
                document.getObjectName(),
                document.getLocation(),
                latestVersion.getVersionNumber(),
                latestVersion.getDocumentDate(),
                latestVersion.getParticipantsCount(),
                latestVersion.getUploadedAt(),
                latestVersion.getUploadedBy().getUsername());
    }

    private DocumentDetailsResponse toDetailsResponse(DocumentEntity document, DocumentVersionEntity latestVersion) {
        return new DocumentDetailsResponse(
                document.getId(),
                document.getDocumentNumber(),
                document.getDocumentType(),
                latestVersion.getObjectCode(),
                latestVersion.getObjectName(),
                latestVersion.getLocation(),
                latestVersion.getDocumentDate(),
                latestVersion.getVersionNumber(),
                latestVersion.getValidationStatus().name(),
                latestVersion.getValidationMessage(),
                latestVersion.getUploadedBy().getUsername(),
                latestVersion.getUploadedAt(),
                fromParticipantsJson(latestVersion.getParticipantsJson()));
    }

    private DocumentVersionResponse toVersionResponse(DocumentVersionEntity versionEntity) {
        return new DocumentVersionResponse(
                versionEntity.getId(),
                versionEntity.getVersionNumber(),
                versionEntity.getDocumentDate(),
                versionEntity.getOriginalFileName(),
                versionEntity.getParticipantsCount(),
                versionEntity.getUploadedBy().getUsername(),
                versionEntity.getUploadedAt(),
                versionEntity.getValidationStatus().name());
    }

    private String toParticipantsJson(List<ParticipantData> participants) {
        try {
            return objectMapper.writeValueAsString(participants);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Не удалось сериализовать участников", exception);
        }
    }

    private List<ParticipantResponse> fromParticipantsJson(String participantsJson) {
        try {
            ParticipantData[] participants = objectMapper.readValue(participantsJson, ParticipantData[].class);
            return java.util.Arrays.stream(participants)
                    .map(participant -> new ParticipantResponse(participant.role(), participant.name()))
                    .toList();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Не удалось прочитать участников из версии документа", exception);
        }
    }

    public record VersionDownload(Resource resource, String originalFileName) {
    }
}
