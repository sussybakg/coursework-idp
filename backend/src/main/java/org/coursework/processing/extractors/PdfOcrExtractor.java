package org.coursework.processing.extractors;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import lombok.extern.log4j.Log4j2;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.coursework.exception.document.OcrException;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.processing.ocr.util.ImageConverter;
import org.opencv.core.Mat;

@Log4j2
public class PdfOcrExtractor extends AbstractOcrExtractor {
	private static final float POINTS_PER_INCH = 72f;
	private static final float DPI = 250f;

	public PdfOcrExtractor(PaddleOcr paddleOcr) {
		super(paddleOcr);
	}

	public PdfOcrExtractor(PaddleOcr paddleOcr, Supplier<OcrSettings> settings) {
		super(paddleOcr, settings);
	}

	@Override
	protected String extractContent(byte[] content, Function<Mat, List<Line>> recognize) {
		StringBuilder text = new StringBuilder();
		try (PDDocument document = Loader.loadPDF(content, "", null, null, IOUtils.createTempFileOnlyStreamCache())) {
			int pages = document.getNumberOfPages();
			for (int page = 0; page < pages; page++) {
				text.append(recognizeAndRelease(renderPage(document, page), recognize)).append('\n');
				log.info("Страница {}/{} готова", page + 1, pages);
			}
		} catch (IOException e) {
			throw new OcrException("Не удалось извлечь текст из документа", e);
		}
		if (text.toString().isBlank())
			throw new OcrException("В PDF не найден текст");
		return text.toString();
	}

	private static Mat renderPage(PDDocument document, int page) throws IOException {
		PDRectangle crop = document.getPage(page).getCropBox();
		PDFRenderer renderer = new PDFRenderer(document);
		renderer.setSubsamplingAllowed(true);
		BufferedImage image = renderer.renderImage(page, renderScale(crop), ImageType.RGB);
		try {
			return ImageConverter.toMat(image);
		} finally {
			image.flush();
		}
	}

	private static float renderScale(PDRectangle crop) {
		double width = crop.getWidth();
		double height = crop.getHeight();
		if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0)
			throw new OcrException("Некорректный размер страницы PDF");

		return (float) Math.min(DPI / POINTS_PER_INCH, OcrPage.scaleToFit(width, height));
	}
}
