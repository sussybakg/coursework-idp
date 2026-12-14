package org.coursework.processing.extractors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import nu.pattern.OpenCV;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.PaddleOcr;
import org.junit.jupiter.api.Test;
import org.opencv.core.Mat;

class PdfOcrExtractorTest {

	@Test
	void oversizedPageIsRenderedWithinPixelBudget() throws IOException {
		OpenCV.loadLocally();
		PaddleOcr ocr = mock(PaddleOcr.class);
		when(ocr.recognize(any(Mat.class))).thenAnswer(call -> {
			Mat image = call.getArgument(0);
			assertTrue(image.cols() <= 4096);
			assertTrue(image.rows() <= 4096);
			assertTrue(image.total() <= 8_000_000);
			return List.of();
		});
		byte[] content;
		try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			PDPage page = new PDPage(new PDRectangle(14_000, 10_000));
			page.setRotation(90);
			pdf.addPage(page);
			pdf.save(output);
			content = output.toByteArray();
		}

		assertThrows(org.coursework.exception.document.OcrException.class, () -> new PdfOcrExtractor(ocr).extract(content));

		verify(ocr).recognize(any(Mat.class));
	}
	@Test
	void settingsAreReadOncePerDocument() throws IOException {
		OpenCV.loadLocally();
		PaddleOcr ocr = mock(PaddleOcr.class);
		var initial = new OcrSettings(0.5, 0.3, 0.6, 3200, 1.5, 3, 1000);
		var updated = new OcrSettings(0.8, 0.3, 0.6, 3200, 1.5, 3, 1000);
		var current = new AtomicReference<>(initial);
		var lookups = new AtomicInteger();
		var initialPages = new AtomicInteger();
		var updatedPages = new AtomicInteger();
		when(ocr.forSettings(initial)).thenReturn(image -> {
			initialPages.incrementAndGet();
			current.set(updated);
			return List.of();
		});
		when(ocr.forSettings(updated)).thenReturn(image -> {
			updatedPages.incrementAndGet();
			return List.of();
		});
		var extractor = new PdfOcrExtractor(ocr, () -> {
			lookups.incrementAndGet();
			return current.get();
		});
		byte[] content;
		try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			pdf.addPage(new PDPage(new PDRectangle(72, 72)));
			pdf.addPage(new PDPage(new PDRectangle(72, 72)));
			pdf.save(output);
			content = output.toByteArray();
		}

		assertThrows(org.coursework.exception.document.OcrException.class, () -> extractor.extract(content));
		assertThrows(org.coursework.exception.document.OcrException.class, () -> extractor.extract(content));

		assertEquals(2, lookups.get());
		assertEquals(2, initialPages.get());
		assertEquals(2, updatedPages.get());
		verify(ocr, times(1)).forSettings(initial);
		verify(ocr, times(1)).forSettings(updated);
	}

}
