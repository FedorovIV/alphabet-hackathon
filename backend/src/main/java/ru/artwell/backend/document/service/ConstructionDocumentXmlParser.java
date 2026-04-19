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
        this.documentBuilderFactory.setNamespaceAware(false);
    }

    public ParsedConstructionDocument parse(byte[] xmlBytes) {
        try {
            Document document = documentBuilderFactory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xmlBytes));

            XPath xPath = XPathFactory.newInstance().newXPath();
            String documentType = xPath.evaluate("/ConstructionDocument/Header/DocumentType", document);
            String documentNumber = xPath.evaluate("/ConstructionDocument/Header/DocumentNumber", document);
            String documentDate = xPath.evaluate("/ConstructionDocument/Header/DocumentDate", document);
            String objectCode = xPath.evaluate("/ConstructionDocument/ConstructionObject/Code", document);
            String objectName = xPath.evaluate("/ConstructionDocument/ConstructionObject/Name", document);
            String location = xPath.evaluate("/ConstructionDocument/ConstructionObject/Location", document);

            NodeList participants = (NodeList) xPath.evaluate(
                    "/ConstructionDocument/Participants/Participant", document, XPathConstants.NODESET);

            List<ParticipantData> participantData = new ArrayList<>();
            for (int index = 0; index < participants.getLength(); index++) {
                String role = xPath.evaluate("Role", participants.item(index));
                String name = xPath.evaluate("Name", participants.item(index));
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
