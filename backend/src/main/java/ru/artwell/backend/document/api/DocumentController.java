package ru.artwell.backend.document.api;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import ru.artwell.backend.audit.api.AuditLogResponse;
import ru.artwell.backend.document.service.SampleDocumentService;
import ru.artwell.backend.document.service.SampleDocumentService.SampleDocumentFile;
import ru.artwell.backend.document.service.DocumentService;
import ru.artwell.backend.document.service.DocumentService.VersionDownload;

@RestController
@RequestMapping("/api")
public class DocumentController {

    private final DocumentService documentService;
    private final SampleDocumentService sampleDocumentService;

    public DocumentController(DocumentService documentService, SampleDocumentService sampleDocumentService) {
        this.documentService = documentService;
        this.sampleDocumentService = sampleDocumentService;
    }

    @PostMapping(path = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(
            @RequestPart("file") MultipartFile file,
            @RequestHeader(value = "X-User", defaultValue = "contractor-demo") String username,
            @RequestHeader(value = "X-Role", defaultValue = "CONTRACTOR") String role) {
        return documentService.upload(file, username, role);
    }

    @GetMapping("/documents")
    public List<DocumentSummaryResponse> listDocuments() {
        return documentService.listDocuments();
    }

    @GetMapping("/documents/{documentId}")
    public DocumentDetailsResponse getDocument(
            @PathVariable Long documentId,
            @RequestHeader(value = "X-User", defaultValue = "customer-demo") String username,
            @RequestHeader(value = "X-Role", defaultValue = "CUSTOMER") String role) {
        return documentService.getDocument(documentId, username, role);
    }

    @GetMapping("/documents/{documentId}/versions")
    public List<DocumentVersionResponse> getVersions(@PathVariable Long documentId) {
        return documentService.getVersions(documentId);
    }

    @GetMapping("/document-versions/{versionId}/file")
    public ResponseEntity<Resource> download(
            @PathVariable Long versionId,
            @RequestHeader(value = "X-User", defaultValue = "customer-demo") String username,
            @RequestHeader(value = "X-Role", defaultValue = "CUSTOMER") String role) {
        VersionDownload download = documentService.downloadVersion(versionId, username, role);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + download.originalFileName() + "\"")
                .body(download.resource());
    }

    @GetMapping("/audit")
    public List<AuditLogResponse> audit() {
        return documentService.recentAudit();
    }

    @GetMapping("/sample-documents")
    public List<SampleDocumentResponse> listSampleDocuments() {
        return sampleDocumentService.list();
    }

    @GetMapping("/sample-documents/{sampleId}/file")
    public ResponseEntity<Resource> downloadSampleDocument(@PathVariable String sampleId) {
        SampleDocumentFile sampleDocument = sampleDocumentService.load(sampleId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + sampleDocument.fileName() + "\"")
                .body(sampleDocument.resource());
    }
}
