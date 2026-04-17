package ru.artwell.backend.document.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ru.artwell.backend.document.service.validation.ValidationResult;
import ru.artwell.backend.support.TestResourceReader;

class XmlValidationServiceTest {

    private final XmlValidationService xmlValidationService = new XmlValidationService("xsd/construction-document.xsd");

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
}
