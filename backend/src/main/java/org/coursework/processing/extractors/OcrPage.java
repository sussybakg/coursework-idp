package org.coursework.processing.extractors;

import java.util.List;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.text.LineAssembler;
import org.coursework.processing.ocr.text.TextCleaner;

final class OcrPage {
	private static final int MAX_PIXELS = 8_000_000;
	private static final int MAX_SIDE = 4096;
	// Allow room for the raster, conversion buffers and the rest of the OCR
	// pipeline.
	private static final int HEAP_BYTES_PER_PIXEL = 32;

	private OcrPage() {
	}

	static double scaleToFit(double width, double height) {
		long pixelBudget = Math.min(MAX_PIXELS, Runtime.getRuntime().maxMemory() / HEAP_BYTES_PER_PIXEL);
		return Math.min(Math.sqrt(pixelBudget / (width * height)), MAX_SIDE / Math.max(width, height));
	}

	static String text(List<Line> lines) {
		return TextCleaner.cleanLines(LineAssembler.assemble(lines));
	}
}
