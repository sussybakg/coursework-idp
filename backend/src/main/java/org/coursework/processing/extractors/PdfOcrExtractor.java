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
import org.coursework.processing.ocr.text.LineAssembler;
import org.coursework.processing.ocr.text.TextCleaner;
import org.opencv.core.Mat;

@Log4j2
public class PdfOcrExtractor implements TextExtractor {
	private static final float POINTS_PER_INCH = 72f;
	private static final float DPI = 250f;
	private static final int MAX_RENDER_PIXELS = 8_000_000;
	private static final int MAX_RENDER_SIDE = 4096;
	private static final int HEAP_BYTES_PER_RENDER_PIXEL = 32;

	private final Supplier<Function<Mat, List<Line>>> recognizer;

	public PdfOcrExtractor(PaddleOcr paddleOcr) {
		this(() -> paddleOcr::recognize);
	}

	public PdfOcrExtractor(PaddleOcr paddleOcr, Supplier<OcrSettings> settings) {
		this(() -> paddleOcr.forSettings(settings.get()));
	}

	private PdfOcrExtractor(Supplier<Function<Mat, List<Line>>> recognizer) {
		this.recognizer = recognizer;
	}

	@Override
	public String extract(byte[] content) {
		Function<Mat, List<Line>> recognize = recognizer.get();
		StringBuilder text = new StringBuilder();
		try (PDDocument document = Loader.loadPDF(content, "", null, null, IOUtils.createTempFileOnlyStreamCache())) {
			int pages = document.getNumberOfPages();
			for (int page = 0; page < pages; page++) {
				text.append(recognizePage(document, page, recognize)).append('\n');
				log.info("Страница {}/{} готова", page + 1, pages);
			}
		} catch (IOException e) {
			throw new OcrException("Не удалось извлечь текст из документа", e);
		}
		return text.toString();
	}

	private static String recognizePage(PDDocument document, int page, Function<Mat, List<Line>> recognize) throws IOException {
		Mat mat = renderPage(document, page);
		try {
			List<Line> lines = recognize.apply(mat);
			return TextCleaner.cleanLines(LineAssembler.assemble(lines));
		} finally {
			mat.release();
		}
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

		// PDFBox can use an extra raster for blend modes, and conversion allocates a BGR buffer.
		long pixelBudget = Math.min(MAX_RENDER_PIXELS, Runtime.getRuntime().maxMemory() / HEAP_BYTES_PER_RENDER_PIXEL);
		double byArea = Math.sqrt(pixelBudget / (width * height));
		double bySide = MAX_RENDER_SIDE / Math.max(width, height);
		return (float) Math.min(DPI / POINTS_PER_INCH, Math.min(byArea, bySide));
	}
}
