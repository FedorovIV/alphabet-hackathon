package ru.artwell.backend.document.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import ru.artwell.backend.common.api.NotFoundException;
import ru.artwell.backend.document.api.SampleDocumentResponse;

@Service
public class SampleDocumentService {

    private final Path configuredRoot;

    public SampleDocumentService(@Value("${app.sample-documents.root:}") String configuredRoot) {
        this.configuredRoot = configuredRoot == null || configuredRoot.isBlank()
                ? null
                : Paths.get(configuredRoot).toAbsolutePath().normalize();
    }

    public List<SampleDocumentResponse> list() {
        Path root = resolveAvailableRoot();
        if (root == null) {
            return List.of();
        }

        try (Stream<Path> files = Files.list(root)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(this::isXmlFile)
                    .sorted(Comparator
                            .comparingInt((Path path) -> sampleOrder(path.getFileName().toString()))
                            .thenComparing(path -> path.getFileName().toString()))
                    .map(this::toResponse)
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать каталог с примерами XML", exception);
        }
    }

    public SampleDocumentFile load(String sampleId) {
        Path root = resolveAvailableRoot();
        if (root == null) {
            throw new NotFoundException("Каталог с примерами XML не найден");
        }

        Path samplePath;
        try {
            samplePath = root.resolve(sampleId).normalize();
        } catch (InvalidPathException exception) {
            throw new NotFoundException("Пример XML не найден");
        }

        if (!samplePath.startsWith(root) || !Files.isRegularFile(samplePath) || !isXmlFile(samplePath)) {
            throw new NotFoundException("Пример XML не найден");
        }

        return new SampleDocumentFile(samplePath.getFileName().toString(), new FileSystemResource(samplePath));
    }

    private SampleDocumentResponse toResponse(Path path) {
        String fileName = path.getFileName().toString();
        return new SampleDocumentResponse(
                fileName,
                fileName,
                sampleTitle(fileName),
                sampleDescription(fileName));
    }

    private boolean isXmlFile(Path path) {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xml");
    }

    private Path resolveAvailableRoot() {
        List<Path> candidates = Stream.of(
                        configuredRoot,
                        Paths.get("sample-data").toAbsolutePath().normalize(),
                        Paths.get("../sample-data").toAbsolutePath().normalize())
                .filter(path -> path != null)
                .distinct()
                .toList();

        for (Path candidate : candidates) {
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }

        return null;
    }

    private int sampleOrder(String fileName) {
        String normalized = fileName.toLowerCase(Locale.ROOT);
        if (normalized.contains("valid-document-v1")) {
            return 1;
        }
        if (normalized.contains("valid-document-v2")) {
            return 2;
        }
        if (normalized.contains("invalid-document")) {
            return 3;
        }
        return 100;
    }

    private String sampleTitle(String fileName) {
        String normalized = fileName.toLowerCase(Locale.ROOT);
        if (normalized.contains("valid-document-v1")) {
            return "Валидный XML, версия 1";
        }
        if (normalized.contains("valid-document-v2")) {
            return "Валидный XML, версия 2";
        }
        if (normalized.contains("invalid-document")) {
            return "Невалидный XML";
        }
        return fileName.replace(".xml", "");
    }

    private String sampleDescription(String fileName) {
        String normalized = fileName.toLowerCase(Locale.ROOT);
        if (normalized.contains("valid-document-v1")) {
            return "Базовый сценарий первой загрузки документа.";
        }
        if (normalized.contains("valid-document-v2")) {
            return "Повторная загрузка того же документа для проверки версионности.";
        }
        if (normalized.contains("invalid-document")) {
            return "Пример с ошибкой XSD-валидации для демонстрации отказа.";
        }
        return "Демо-файл для ручной проверки загрузки.";
    }

    public record SampleDocumentFile(String fileName, Resource resource) {
    }
}
