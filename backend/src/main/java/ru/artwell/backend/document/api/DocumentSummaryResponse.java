package ru.artwell.backend.document.api;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DocumentSummaryResponse(
        Long id,
        String documentNumber,
        String documentType,
        String objectName,
        String location,
        int currentVersionNumber,
        LocalDate currentDocumentDate,
        int participantsCount,
        LocalDateTime uploadedAt,
        String uploadedBy) {
}
