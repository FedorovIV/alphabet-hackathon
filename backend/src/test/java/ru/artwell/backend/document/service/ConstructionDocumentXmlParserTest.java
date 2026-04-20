package ru.artwell.backend.document.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ru.artwell.backend.document.model.ParsedConstructionDocument;
import ru.artwell.backend.support.TestResourceReader;

class ConstructionDocumentXmlParserTest {

    private final ConstructionDocumentXmlParser parser = new ConstructionDocumentXmlParser();

    @Test
    void extractsKeyFieldsFromXmlDocument() {
        ParsedConstructionDocument parsedDocument = parser.parse(
                TestResourceReader.readBytes("samples/valid-document-v1.xml"));

        assertThat(parsedDocument.documentType()).isEqualTo("INPUT_CONTROL_ACT");
        assertThat(parsedDocument.documentNumber()).isEqualTo("IK-2026-0001");
        assertThat(parsedDocument.documentDate()).hasToString("2026-04-17");
        assertThat(parsedDocument.objectCode()).isEqualTo("OBJ-77");
        assertThat(parsedDocument.objectName()).isEqualTo("Жилой комплекс Северный");
        assertThat(parsedDocument.location()).isEqualTo("Москва, ул. Примерная, 10");
        assertThat(parsedDocument.participants()).hasSize(2);
        assertThat(parsedDocument.participants().getFirst().role()).isEqualTo("Подрядчик");
        assertThat(parsedDocument.participants().getFirst().name()).isEqualTo("ООО СтройМонтаж");
    }

    @Test
    void extractsKeyFieldsFromNamespacedXmlDocument() {
        ParsedConstructionDocument parsedDocument = parser.parse(
                TestResourceReader.readBytes("samples/valid-document-namespaced.xml"));

        assertThat(parsedDocument.documentType()).isEqualTo("INPUT_CONTROL_ACT");
        assertThat(parsedDocument.documentNumber()).isEqualTo("IK-2026-0100");
        assertThat(parsedDocument.documentDate()).hasToString("2026-04-18");
        assertThat(parsedDocument.objectCode()).isEqualTo("OBJ-100");
        assertThat(parsedDocument.objectName()).isEqualTo("Жилой комплекс Восточный");
        assertThat(parsedDocument.location()).isEqualTo("Казань, ул. Схемная, 5");
        assertThat(parsedDocument.participants()).hasSize(1);
        assertThat(parsedDocument.participants().getFirst().role()).isEqualTo("Подрядчик");
        assertThat(parsedDocument.participants().getFirst().name()).isEqualTo("ООО Проверка Схем");
    }
}
