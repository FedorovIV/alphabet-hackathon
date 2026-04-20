package ru.artwell.backend.document.service;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import ru.artwell.backend.common.api.BadRequestException;
import ru.artwell.backend.document.model.ParsedConstructionDocument;
import ru.artwell.backend.document.model.ParticipantData;

@Service
public class ConstructionDocumentXmlParser {

    private final DocumentBuilderFactory documentBuilderFactory;

    public ConstructionDocumentXmlParser() {
        this.documentBuilderFactory = DocumentBuilderFactory.newInstance();
        this.documentBuilderFactory.setNamespaceAware(true);
        try {
            this.documentBuilderFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            this.documentBuilderFactory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            this.documentBuilderFactory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        } catch (Exception exception) {
            throw new IllegalStateException("Не удалось настроить безопасный XML-парсер", exception);
        }
    }

    public ParsedConstructionDocument parse(byte[] xmlBytes) {
        try {
            Document document = documentBuilderFactory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xmlBytes));

            XPath xPath = XPathFactory.newInstance().newXPath();
            String rootPath = "/*[local-name()='ConstructionDocument']";
            String documentType = xPath.evaluate(rootPath
                    + "/*[local-name()='Header']/*[local-name()='DocumentType']", document);
            String documentNumber = xPath.evaluate(rootPath
                    + "/*[local-name()='Header']/*[local-name()='DocumentNumber']", document);
            String documentDate = xPath.evaluate(rootPath
                    + "/*[local-name()='Header']/*[local-name()='DocumentDate']", document);
            String objectCode = xPath.evaluate(rootPath
                    + "/*[local-name()='ConstructionObject']/*[local-name()='Code']", document);
            String objectName = xPath.evaluate(rootPath
                    + "/*[local-name()='ConstructionObject']/*[local-name()='Name']", document);
            String location = xPath.evaluate(rootPath
                    + "/*[local-name()='ConstructionObject']/*[local-name()='Location']", document);

            NodeList participants = (NodeList) xPath.evaluate(
                    rootPath + "/*[local-name()='Participants']/*[local-name()='Participant']",
                    document, XPathConstants.NODESET);

            List<ParticipantData> participantData = new ArrayList<>();
            for (int index = 0; index < participants.getLength(); index++) {
                String role = xPath.evaluate("*[local-name()='Role']", participants.item(index));
                String name = xPath.evaluate("*[local-name()='Name']", participants.item(index));
                participantData.add(new ParticipantData(role, name));
            }

            return new ParsedConstructionDocument(
                    documentType,
                    documentNumber,
                    LocalDate.parse(documentDate),
                    objectCode,
                    objectName,
                    location,
                    participantData);
        } catch (Exception exception) {
            throw new BadRequestException("Не удалось распарсить XML: " + exception.getMessage());
        }
    }
}
