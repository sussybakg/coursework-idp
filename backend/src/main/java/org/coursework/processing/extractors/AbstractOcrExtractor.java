package org.coursework.processing.extractors;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.PaddleOcr;
import org.opencv.core.Mat;

public abstract class AbstractOcrExtractor implements TextExtractor {
	private final Supplier<Function<Mat, List<Line>>> recognizer;

	protected AbstractOcrExtractor(PaddleOcr ocr) {
		this.recognizer = () -> ocr::recognize;
	}

	protected AbstractOcrExtractor(PaddleOcr ocr, Supplier<OcrSettings> settings) {
		this.recognizer = () -> ocr.forSettings(settings.get());
	}

	@Override
	public final String extract(byte[] content) {
		// Use a single settings snapshot for every page of this document.
		return extractContent(content, recognizer.get());
	}

	protected abstract String extractContent(byte[] content, Function<Mat, List<Line>> recognize);

	protected final String recognizeAndRelease(Mat pixels, Function<Mat, List<Line>> recognize) {
		try {
			return OcrPage.text(recognize.apply(pixels));
		} finally {
			pixels.release();
		}
	}
}
