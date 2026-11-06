package org.coursework.document.processing.extractors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.coursework.exception.ExtractorException;

public class PdfExtractor implements TextExtractor {
    @Override
    public String extract(byte[] content) {
        try (PDDocument doc = Loader.loadPDF(content)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        } catch (Exception e){
            throw new ExtractorException("Не удалось извлечь текст из файла", e);
        }
    }
}
