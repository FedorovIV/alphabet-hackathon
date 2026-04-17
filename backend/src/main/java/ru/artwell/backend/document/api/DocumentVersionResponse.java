package ru.artwell.backend.document.api;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DocumentVersionResponse(
        Long id,
        int versionNumber,
        LocalDate documentDate,
        String originalFileName,
        int participantsCount,
        String uploadedBy,
        LocalDateTime uploadedAt,
        String validationStatus) {
}
