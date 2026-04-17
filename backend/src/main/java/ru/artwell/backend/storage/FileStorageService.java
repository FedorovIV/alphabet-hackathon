package ru.artwell.backend.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import ru.artwell.backend.common.api.NotFoundException;

@Service
public class FileStorageService {

    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final Path storageRoot;

    public FileStorageService(@Value("${app.storage.root}") String storageRoot) {
        this.storageRoot = Path.of(storageRoot).toAbsolutePath().normalize();
    }

    public StoredFile save(String originalFileName, byte[] content, String documentNumber, int versionNumber) {
        try {
            Files.createDirectories(storageRoot);
            String safeDocumentNumber = documentNumber.replaceAll("[^a-zA-Z0-9_-]", "_");
            String storedFileName = safeDocumentNumber + "_v" + versionNumber + "_"
                    + FILE_TIMESTAMP.format(LocalDateTime.now()) + ".xml";
            Path targetPath = storageRoot.resolve(storedFileName);
            Files.write(targetPath, content, StandardOpenOption.CREATE_NEW);
            return new StoredFile(originalFileName, storedFileName, targetPath.toString());
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить XML-файл: " + exception.getMessage(), exception);
        }
    }

    public Resource load(String filePath) {
        FileSystemResource resource = new FileSystemResource(Path.of(filePath));
        if (!resource.exists()) {
            throw new NotFoundException("Файл версии документа не найден");
        }
        return resource;
    }
}
