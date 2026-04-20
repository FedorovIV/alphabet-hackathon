package ru.artwell.backend.document.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import ru.artwell.backend.audit.persistence.AuditLogRepository;
import ru.artwell.backend.document.model.DocumentEntity;
import ru.artwell.backend.document.model.DocumentVersionEntity;
import ru.artwell.backend.document.persistence.DocumentRepository;
import ru.artwell.backend.document.persistence.DocumentVersionRepository;
import ru.artwell.backend.support.TestResourceReader;
import ru.artwell.backend.user.persistence.AppUserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentControllerIntegrationTest {

    @TempDir
    static Path storageRoot;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("app.storage.root", () -> storageRoot.resolve("xml-storage").toString());
        registry.add("app.validation.schema-root", DocumentControllerIntegrationTest::resolveSchemaRoot);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentVersionRepository documentVersionRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @BeforeEach
    void clearState() throws Exception {
        auditLogRepository.deleteAll();
        documentVersionRepository.deleteAll();
        documentRepository.deleteAll();
        appUserRepository.deleteAll();
        Files.createDirectories(storageRoot.resolve("xml-storage"));
    }

    @Test
    void uploadsNewDocumentCreatesVersionAndReturnsItInList() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(asMultipart("samples/valid-document-v1.xml", "v1.xml"))
                        .header("X-User", "contractor-demo")
                        .header("X-Role", "CONTRACTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentNumber").value("IK-2026-0001"))
                .andExpect(jsonPath("$.versionNumber").value(1))
                .andExpect(jsonPath("$.validationStatus").value("VALID"));

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentNumber").value("IK-2026-0001"))
                .andExpect(jsonPath("$[0].currentVersionNumber").value(1))
                .andExpect(jsonPath("$[0].participantsCount").value(2));

        mockMvc.perform(get("/api/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("UPLOAD"));
    }

    @Test
    void secondUploadWithSameNumberCreatesNewVersion() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(asMultipart("samples/valid-document-v1.xml", "v1.xml"))
                        .header("X-User", "contractor-demo")
                        .header("X-Role", "CONTRACTOR"))
                .andExpect(status().isOk());

        mockMvc.perform(multipart("/api/documents/upload")
                        .file(asMultipart("samples/valid-document-v2.xml", "v2.xml"))
                        .header("X-User", "contractor-demo")
                        .header("X-Role", "CONTRACTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNumber").value(2));

        Long documentId = documentRepository.findAll().stream()
                .map(DocumentEntity::getId)
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/api/documents/" + documentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].versionNumber").value(2))
                .andExpect(jsonPath("$[1].versionNumber").value(1));

        mockMvc.perform(get("/api/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("NEW_VERSION"));
    }

    @Test
    void rejectsInvalidXmlAndKeepsValidationFailureInAudit() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(asMultipart("samples/invalid-document.xml", "broken.xml"))
                        .header("X-User", "contractor-demo")
                        .header("X-Role", "CONTRACTOR"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("DocumentDate")));

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("VALIDATION_FAILED"));
    }

    @Test
    void downloadsOriginalXmlForDocumentVersion() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(asMultipart("samples/valid-document-v1.xml", "v1.xml"))
                        .header("X-User", "contractor-demo")
                        .header("X-Role", "CONTRACTOR"))
                .andExpect(status().isOk());

        Long versionId = documentVersionRepository.findAll().stream()
                .map(DocumentVersionEntity::getId)
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/api/document-versions/" + versionId + "/file")
                        .header("X-User", "customer-demo")
                        .header("X-Role", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("filename=\"v1.xml\"")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML));
    }

    @Test
    void uploadsNamespacedXmlUsingSchemaResolvedFromExternalCatalog() throws Exception {
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(asMultipart("samples/valid-document-namespaced.xml", "namespaced.xml"))
                        .header("X-User", "contractor-demo")
                        .header("X-Role", "CONTRACTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentNumber").value("IK-2026-0100"))
                .andExpect(jsonPath("$.validationStatus").value("VALID"));

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentNumber").value("IK-2026-0100"));
    }

    private MockMultipartFile asMultipart(String resourcePath, String fileName) {
        return new MockMultipartFile("file", fileName, MediaType.APPLICATION_XML_VALUE,
                TestResourceReader.readBytes(resourcePath));
    }

    private static String resolveSchemaRoot() {
        try {
            Path resourcePath = Paths.get(DocumentControllerIntegrationTest.class.getClassLoader()
                    .getResource("schema-root")
                    .toURI());
            return resourcePath.toString();
        } catch (URISyntaxException exception) {
            throw new IllegalStateException("Не удалось определить путь до тестовых XSD", exception);
        }
    }
}
