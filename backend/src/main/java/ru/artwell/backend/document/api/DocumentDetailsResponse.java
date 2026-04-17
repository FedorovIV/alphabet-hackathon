package ru.artwell.backend.document.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DocumentDetailsResponse(
        Long id,
        String documentNumber,
        String documentType,
        String objectCode,
        String objectName,
        String location,
        LocalDate currentDocumentDate,
        int currentVersionNumber,
        String validationStatus,
        String validationMessage,
        String uploadedBy,
        LocalDateTime uploadedAt,
        List<ParticipantResponse> participants) {
}
