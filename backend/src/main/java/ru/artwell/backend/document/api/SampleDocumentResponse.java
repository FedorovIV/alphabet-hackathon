package ru.artwell.backend.document.api;

public record SampleDocumentResponse(
        String id,
        String fileName,
        String title,
        String description) {
}
