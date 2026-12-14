package org.coursework.processing.extractors;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.coursework.exception.document.OcrException;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.processing.ocr.util.ImageConverter;
import org.opencv.core.Mat;

public final class ImageOcrExtractor extends AbstractOcrExtractor {
	public ImageOcrExtractor(PaddleOcr ocr, Supplier<OcrSettings> settings) {
		super(ocr, settings);
	}

	@Override
	protected String extractContent(byte[] content, Function<Mat, List<Line>> recognize) {
		String text = recognizeAndRelease(readPixels(content), recognize);
		if (text.isBlank())
			throw new OcrException("На изображении не найден текст");
		return text;
	}

	private static Mat readPixels(byte[] content) {
		try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(content))) {
			var readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext())
				throw new OcrException("Изображение повреждено или имеет неверный формат");
			var reader = readers.next();
			try {
				String format = reader.getFormatName();
				if (!"png".equalsIgnoreCase(format) && !"jpeg".equalsIgnoreCase(format))
					throw new OcrException("OCR изображений поддерживает только JPG и PNG");
				reader.setInput(input, true, true);
				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				double scale = OcrPage.scaleToFit(width, height);
				int step = scale < 1 ? (int) Math.ceil(1 / scale) : 1;
				var parameters = reader.getDefaultReadParam();
				parameters.setSourceSubsampling(step, step, 0, 0);
				BufferedImage image = reader.read(0, parameters);
				try {
					return ImageConverter.toMat(image);
				} finally {
					image.flush();
				}
			} finally {
				reader.dispose();
			}
		} catch (IOException e) {
			throw new OcrException("Не удалось прочитать изображение для OCR", e);
		}
	}
}
