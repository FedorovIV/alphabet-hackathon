package ru.artwell.backend.document.service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.xml.sax.SAXException;

import ru.artwell.backend.document.service.validation.ValidationResult;

@Service
public class XmlValidationService {

    private final String xsdPath;

    public XmlValidationService() {
        this("xsd/construction-document.xsd");
    }

    public XmlValidationService(String xsdPath) {
        this.xsdPath = xsdPath;
    }

    public ValidationResult validate(byte[] xmlBytes) {
        try (InputStream xsdStream = new ClassPathResource(xsdPath).getInputStream()) {
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            Schema schema = schemaFactory.newSchema(new StreamSource(xsdStream));
            Validator validator = schema.newValidator();
            validator.validate(new StreamSource(new ByteArrayInputStream(xmlBytes)));
            return new ValidationResult(true, "XML прошёл XSD-валидацию");
        } catch (SAXException exception) {
            return new ValidationResult(false, exception.getMessage());
        } catch (Exception exception) {
            return new ValidationResult(false, "Не удалось выполнить XSD-валидацию: " + exception.getMessage());
        }
    }
}
