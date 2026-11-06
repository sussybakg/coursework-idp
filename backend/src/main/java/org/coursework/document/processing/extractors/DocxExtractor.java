package org.coursework.document.processing.extractors;

import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.coursework.exception.ExtractorException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

public class DocxExtractor implements TextExtractor {
    @Override
    public String extract(byte[] content) {
        try (InputStream is = new ByteArrayInputStream(content)) {
            XWPFDocument document = new XWPFDocument(is);
            XWPFWordExtractor extractor = new XWPFWordExtractor(document);
            return extractor.getText();
        } catch (Exception e) {
            throw new ExtractorException("Не удалось извлечь текст из файла");
        }
    }
}
