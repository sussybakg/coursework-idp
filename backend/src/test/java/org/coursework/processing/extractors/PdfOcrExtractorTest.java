package org.coursework.processing.extractors;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import nu.pattern.OpenCV;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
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

		new PdfOcrExtractor(ocr).extract(content);

		verify(ocr).recognize(any(Mat.class));
	}
}
