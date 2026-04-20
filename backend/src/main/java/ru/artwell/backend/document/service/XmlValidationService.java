package ru.artwell.backend.document.service;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import javax.xml.XMLConstants;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.xml.sax.SAXException;

import ru.artwell.backend.document.service.validation.ValidationResult;

@Service
public class XmlValidationService {

    private static final String LEGACY_SCHEMA_KEY = "__legacy__";
    private static final String LEGACY_SCHEMA_PATH = "xsd/construction-document.xsd";

    private final Path schemaRoot;
    private final String legacySchemaPath;
    private final Map<String, Schema> schemaCache;
    private final XMLInputFactory xmlInputFactory;

    @Autowired
    public XmlValidationService(@Value("${app.validation.schema-root:docs/xsd}") String schemaRootPath) {
        this(schemaRootPath, LEGACY_SCHEMA_PATH);
    }

    XmlValidationService(String schemaRootPath, String legacySchemaPath) {
        this.schemaRoot = schemaRootPath == null || schemaRootPath.isBlank()
                ? null
                : Paths.get(schemaRootPath).toAbsolutePath().normalize();
        this.legacySchemaPath = legacySchemaPath;
        this.schemaCache = new ConcurrentHashMap<>();
        this.xmlInputFactory = XMLInputFactory.newFactory();
        this.xmlInputFactory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        this.xmlInputFactory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
    }

    public ValidationResult validate(byte[] xmlBytes) {
        try {
            Schema schema = resolveSchema(xmlBytes);
            Validator validator = schema.newValidator();
            validator.validate(new StreamSource(new ByteArrayInputStream(xmlBytes)));
            return new ValidationResult(true, "XML прошёл XSD-валидацию");
        } catch (SchemaResolutionException exception) {
            return new ValidationResult(false, exception.getMessage());
        } catch (SAXException exception) {
            return new ValidationResult(false, exception.getMessage());
        } catch (Exception exception) {
            return new ValidationResult(false, "Не удалось выполнить XSD-валидацию: " + exception.getMessage());
        }
    }

    private Schema resolveSchema(byte[] xmlBytes) {
        String schemaKey = resolveSchemaKey(xmlBytes);
        Schema cachedSchema = schemaCache.get(schemaKey);
        if (cachedSchema != null) {
            return cachedSchema;
        }

        Schema loadedSchema = loadSchema(schemaKey);
        schemaCache.put(schemaKey, loadedSchema);
        return loadedSchema;
    }

    private String resolveSchemaKey(byte[] xmlBytes) {
        return resolveSchemaDirectory(xmlBytes).orElse(LEGACY_SCHEMA_KEY);
    }

    private Optional<String> resolveSchemaDirectory(byte[] xmlBytes) {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(xmlBytes)) {
            XMLStreamReader reader = xmlInputFactory.createXMLStreamReader(inputStream);
            while (reader.hasNext()) {
                int eventType = reader.next();
                if (eventType != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }

                String namespaceUri = reader.getNamespaceURI();
                String schemaLocation = reader.getAttributeValue(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI,
                        "schemaLocation");
                String noNamespaceSchemaLocation = reader.getAttributeValue(
                        XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "noNamespaceSchemaLocation");

                Optional<String> schemaDirectory = extractSchemaDirectoryFromSchemaLocation(namespaceUri, schemaLocation)
                        .or(() -> extractSchemaDirectoryFromUri(noNamespaceSchemaLocation))
                        .or(() -> extractSchemaDirectoryFromUri(namespaceUri));
                reader.close();
                return schemaDirectory;
            }
            throw new SchemaResolutionException("Не удалось определить корневой элемент XML");
        } catch (SchemaResolutionException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new SchemaResolutionException("Не удалось определить XSD-схему: " + exception.getMessage(),
                    exception);
        }
    }

    private Optional<String> extractSchemaDirectoryFromSchemaLocation(String namespaceUri, String schemaLocation) {
        if (schemaLocation == null || schemaLocation.isBlank()) {
            return Optional.empty();
        }

        String[] tokens = schemaLocation.trim().split("\\s+");
        if (tokens.length >= 2 && namespaceUri != null && !namespaceUri.isBlank()) {
            for (int index = 0; index < tokens.length - 1; index += 2) {
                if (namespaceUri.equals(tokens[index])) {
                    return extractSchemaDirectoryFromUri(tokens[index + 1]);
                }
            }
        }

        return extractSchemaDirectoryFromUri(tokens[tokens.length - 1]);
    }

    private Optional<String> extractSchemaDirectoryFromUri(String uri) {
        if (uri == null || uri.isBlank()) {
            return Optional.empty();
        }

        String normalizedUri = uri;
        int queryIndex = normalizedUri.indexOf('?');
        if (queryIndex >= 0) {
            normalizedUri = normalizedUri.substring(0, queryIndex);
        }

        int fragmentIndex = normalizedUri.indexOf('#');
        if (fragmentIndex >= 0) {
            normalizedUri = normalizedUri.substring(0, fragmentIndex);
        }

        int slashIndex = normalizedUri.lastIndexOf('/');
        String lastSegment = slashIndex >= 0 ? normalizedUri.substring(slashIndex + 1) : normalizedUri;
        if (lastSegment.isBlank()) {
            return Optional.empty();
        }

        if (lastSegment.endsWith(".xsd")) {
            return Optional.of(lastSegment.substring(0, lastSegment.length() - 4));
        }

        return Optional.of(lastSegment);
    }

    private Schema loadSchema(String schemaKey) {
        if (LEGACY_SCHEMA_KEY.equals(schemaKey)) {
            return loadLegacySchema();
        }

        if (schemaRoot == null) {
            throw new SchemaResolutionException("Не настроен каталог XSD-схем для документа с namespace");
        }

        Path xsdPath = schemaRoot.resolve(schemaKey)
                .resolve("idActs")
                .resolve(schemaKey + ".xsd")
                .normalize();

        if (!xsdPath.startsWith(schemaRoot) || !Files.exists(xsdPath)) {
            throw new SchemaResolutionException("Не найдена XSD-схема для директории '" + schemaKey
                    + "': " + xsdPath);
        }

        try {
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            return schemaFactory.newSchema(xsdPath.toFile());
        } catch (Exception exception) {
            throw new IllegalStateException("Не удалось инициализировать XSD-схему: " + xsdPath, exception);
        }
    }

    private Schema loadLegacySchema() {
        try {
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            return schemaFactory.newSchema(new ClassPathResource(legacySchemaPath).getURL());
        } catch (Exception exception) {
            throw new IllegalStateException("Не удалось инициализировать XSD-схему: " + legacySchemaPath,
                    exception);
        }
    }

    private static final class SchemaResolutionException extends RuntimeException {

        private SchemaResolutionException(String message) {
            super(message);
        }

        private SchemaResolutionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
