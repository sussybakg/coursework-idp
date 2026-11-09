package org.coursework.document.processing.extractors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.coursework.document.processing.ocr.Line;
import org.coursework.document.processing.ocr.PaddleOcr;
import org.coursework.exception.OcrException;
import org.opencv.core.Mat;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

import static org.coursework.document.processing.ocr.OcrHelpers.toMat;

public class PdfOcrExtractor implements TextExtractor {
    private static final float DPI = 250f; // 200-300: higher = better for small text, but slower

    private final PaddleOcr paddleOcr;

    public PdfOcrExtractor(PaddleOcr paddleOcr) {
        this.paddleOcr = paddleOcr;
    }

    @Override
    public String extract(byte[] content) {
        StringBuilder out = new StringBuilder();
        try (PDDocument doc = Loader.loadPDF(content)) {
            PDFRenderer renderer = new PDFRenderer(doc);
            int pages = doc.getNumberOfPages();
            for (int i = 0; i < pages; i++) {
                BufferedImage img = renderer.renderImageWithDPI(i, DPI, ImageType.RGB);
                Mat mat = toMat(img);
                try {
                    List<Line> lines = paddleOcr.recognize(mat);
                    out.append("--- Страница ").append(i + 1).append(" ---\n");
                    lines.forEach(line -> {out.append(line.text()).append("\n");});
                    out.append('\n');
                } finally {
                    mat.release();
                }
                System.out.printf("Страница %d/%d готова%n", i + 1, pages);
            }
        } catch (IOException e) {
            throw new OcrException("Не удалось извлечь текст из документа", e);
        }

        return out.toString();
    }
}
