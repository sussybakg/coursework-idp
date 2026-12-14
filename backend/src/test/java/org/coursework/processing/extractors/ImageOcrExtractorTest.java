package org.coursework.processing.extractors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import nu.pattern.OpenCV;
import org.coursework.exception.document.OcrException;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.PaddleOcr;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.opencv.core.Mat;
import org.opencv.core.Point;

class ImageOcrExtractorTest {
	private static final OcrSettings SETTINGS = new OcrSettings(0.5, 0.3, 0.6, 3200, 1.5, 3, 1000);

	@BeforeAll
	static void loadOpenCv() {
		OpenCV.loadLocally();
	}

	@Test
	void subsamplesWidePngAndCompositesTransparencyOverWhite() throws IOException {
		PaddleOcr ocr = mock(PaddleOcr.class);
		when(ocr.forSettings(SETTINGS)).thenReturn(image -> {
			assertTrue(image.cols() <= 4096);
			assertEquals(255, image.get(0, 0)[0]);
			var corners = new Point[]{new Point(0, 0), new Point(50, 0), new Point(50, 15), new Point(0, 15)};
			return List.of(new Line(corners, "СЧЕТ 12345", 1));
		});

		var extractor = new ImageOcrExtractor(ocr, () -> SETTINGS);
		assertEquals("СЧЕТ 12345", extractor.extract(imageBytes("png", BufferedImage.TYPE_INT_ARGB, 5000)).strip());
	}

	@Test
	void reportsAnErrorForBlankJpegAndCorruptImage() throws IOException {
		PaddleOcr ocr = mock(PaddleOcr.class);
		when(ocr.forSettings(SETTINGS)).thenReturn(image -> List.of());
		var extractor = new ImageOcrExtractor(ocr, () -> SETTINGS);

		assertThrows(OcrException.class, () -> extractor.extract(imageBytes("jpeg", BufferedImage.TYPE_INT_RGB, 64)));
		assertThrows(OcrException.class, () -> extractor.extract(new byte[]{1, 2, 3}));
	}

	@Test
	void releasesImageWhenRecognitionFails() throws IOException {
		PaddleOcr ocr = mock(PaddleOcr.class);
		var captured = new AtomicReference<Mat>();
		when(ocr.forSettings(SETTINGS)).thenReturn(image -> {
			captured.set(image);
			throw new OcrException("Ошибка распознавания");
		});
		AbstractOcrExtractor extractor = new ImageOcrExtractor(ocr, () -> SETTINGS);
		byte[] image = imageBytes("png", BufferedImage.TYPE_INT_RGB, 64);
		assertThrows(OcrException.class, () -> extractor.extract(image));
		assertTrue(captured.get().empty());
	}

	private static byte[] imageBytes(String format, int type, int width) throws IOException {
		var output = new ByteArrayOutputStream();
		var image = new BufferedImage(width, 64, type);
		assertTrue(ImageIO.write(image, format, output));
		return output.toByteArray();
	}
}
