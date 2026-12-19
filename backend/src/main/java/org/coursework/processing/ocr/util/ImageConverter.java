package org.coursework.processing.ocr.util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import org.opencv.core.CvType;
import org.opencv.core.Mat;

public final class ImageConverter {
	private static final int CHANNELS = 3;

	private ImageConverter() {
	}

	public static Mat toMat(BufferedImage source) {
		BufferedImage bgr = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
		Graphics2D graphics = bgr.createGraphics();
		try {
			graphics.drawImage(source, 0, 0, Color.WHITE, null);
		} finally {
			graphics.dispose();
		}

		byte[] pixels = ((DataBufferByte) bgr.getRaster().getDataBuffer()).getData();
		Mat mat = new Mat(bgr.getHeight(), bgr.getWidth(), CvType.CV_8UC3);
		mat.put(0, 0, pixels);
		return mat;
	}

	public static float[] toChw(Mat bgr, Normalization normalization, int paddedWidth) {
		int height = bgr.rows();
		int width = bgr.cols();
		byte[] pixels = new byte[height * width * CHANNELS];
		bgr.get(0, 0, pixels);

		float[] tensor = new float[CHANNELS * height * paddedWidth];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int pixelStart = (y * width + x) * CHANNELS;
				for (int channel = 0; channel < CHANNELS; channel++) {
					float value = (pixels[pixelStart + channel] & 0xFF) / 255f;
					int index = channel * height * paddedWidth + y * paddedWidth + x;
					tensor[index] = (value - normalization.mean()[channel]) / normalization.std()[channel];
				}
			}
		}
		return tensor;
	}
}
