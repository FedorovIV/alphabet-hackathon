package ru.artwell.backend.document.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import ru.artwell.backend.document.service.validation.ValidationResult;
import ru.artwell.backend.support.TestResourceReader;

class XmlValidationServiceTest {

    private final XmlValidationService xmlValidationService =
            new XmlValidationService(resolveSchemaRoot(), "xsd/construction-document.xsd");

    @Test
    void validatesSupportedXmlAgainstXsd() {
        ValidationResult validationResult = xmlValidationService.validate(
                TestResourceReader.readBytes("samples/valid-document-v1.xml"));

        assertThat(validationResult.valid()).isTrue();
        assertThat(validationResult.message()).isEqualTo("XML прошёл XSD-валидацию");
    }

    @Test
    void returnsReadableMessageWhenXmlDoesNotMatchSchema() {
        ValidationResult validationResult = xmlValidationService.validate(
                TestResourceReader.readBytes("samples/invalid-document.xml"));

        assertThat(validationResult.valid()).isFalse();
        assertThat(validationResult.message()).contains("DocumentDate");
    }

    @Test
    void validatesNamespacedXmlUsingSchemaDirectoryResolvedFromSchemaLocation() {
        ValidationResult validationResult = xmlValidationService.validate(
                TestResourceReader.readBytes("samples/valid-document-namespaced.xml"));

        assertThat(validationResult.valid()).isTrue();
        assertThat(validationResult.message()).isEqualTo("XML прошёл XSD-валидацию");
    }

    @Test
    void returnsValidationErrorForNamespacedXmlWhenSchemaRulesAreViolated() {
        ValidationResult validationResult = xmlValidationService.validate(
                TestResourceReader.readBytes("samples/invalid-document-namespaced.xml"));

        assertThat(validationResult.valid()).isFalse();
        assertThat(validationResult.message()).contains("DocumentDate");
    }

    @Test
    void returnsReadableMessageWhenSchemaDirectoryIsMissing() {
        ValidationResult validationResult = xmlValidationService.validate(
                TestResourceReader.readBytes("samples/unknown-schema-document.xml"));

        assertThat(validationResult.valid()).isFalse();
        assertThat(validationResult.message()).contains("Не найдена XSD-схема");
    }

    private static String resolveSchemaRoot() {
        try {
            Path resourcePath = Paths.get(XmlValidationServiceTest.class.getClassLoader()
                    .getResource("schema-root")
                    .toURI());
            return resourcePath.toString();
        } catch (URISyntaxException exception) {
            throw new IllegalStateException("Не удалось определить путь до тестовых XSD", exception);
        }
    }
}
