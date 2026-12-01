package org.coursework.processing.extractors;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

import lombok.extern.log4j.Log4j2;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.coursework.exception.document.OcrException;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.processing.ocr.util.ImageConverter;
import org.coursework.processing.ocr.text.LineAssembler;
import org.coursework.processing.ocr.text.TextCleaner;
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
		StringBuilder text = new StringBuilder();
		try (PDDocument document = Loader.loadPDF(content)) {
			PDFRenderer renderer = new PDFRenderer(document);
			int pages = document.getNumberOfPages();
			for (int page = 0; page < pages; page++) {
				text.append(recognizePage(renderer, page)).append('\n');
				log.info("Страница {}/{} готова", page + 1, pages);
			}
		} catch (IOException e) {
			throw new OcrException("Не удалось извлечь текст из документа", e);
		}
		return text.toString();
	}

	private String recognizePage(PDFRenderer renderer, int page) throws IOException {
		BufferedImage image = renderer.renderImageWithDPI(page, DPI, ImageType.RGB);
		Mat mat = ImageConverter.toMat(image);
		try {
			List<Line> lines = paddleOcr.recognize(mat);
			return TextCleaner.cleanLines(LineAssembler.assemble(lines));
		} finally {
			mat.release();
		}
	}
}
