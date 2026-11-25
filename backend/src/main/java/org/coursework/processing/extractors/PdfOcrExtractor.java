package org.coursework.processing.extractors;

import static org.coursework.processing.ocr.OcrHelpers.toMat;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

import lombok.extern.log4j.Log4j2;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.coursework.exception.OcrException;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.LineAssembler;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.processing.ocr.TextCleaner;
import org.opencv.core.Mat;

@Log4j2
public class PdfOcrExtractor implements TextExtractor {
	private static final float DPI = 250f;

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
                    out.append(TextCleaner.cleanLines(LineAssembler.assemble(lines)));
					out.append('\n');
				} finally {
					mat.release();
				}
				log.info("Страница {}/{} готова", i + 1, pages);
			}
		} catch (IOException e) {
			throw new OcrException("Не удалось извлечь текст из документа", e);
		}

		return out.toString();
	}
}
