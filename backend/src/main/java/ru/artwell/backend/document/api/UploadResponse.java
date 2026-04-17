package ru.artwell.backend.document.api;

import java.time.LocalDate;

public record UploadResponse(
        Long documentId,
        Long versionId,
        String documentNumber,
        String documentType,
        int versionNumber,
        String objectName,
        LocalDate documentDate,
        String validationStatus,
        String validationMessage) {
}
