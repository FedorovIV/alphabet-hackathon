package ru.artwell.backend.document.model;

import java.time.LocalDate;
import java.util.List;

public record ParsedConstructionDocument(
        String documentType,
        String documentNumber,
        LocalDate documentDate,
        String objectCode,
        String objectName,
        String location,
        List<ParticipantData> participants) {
}
