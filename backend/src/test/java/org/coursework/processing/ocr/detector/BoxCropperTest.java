package org.coursework.processing.ocr.detector;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import nu.pattern.OpenCV;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;

@DisplayName("Вырезание боксов из изображения")
class BoxCropperTest {

	@BeforeAll
	static void loadOpenCV() {
		OpenCV.loadLocally();
	}

	private static Mat solidImage(int width, int height) {
		Mat mat = new Mat(width, height, CvType.CV_8UC3);
		mat.setTo(new org.opencv.core.Scalar(255, 255, 255));
		return mat;
	}

	private static Point[] box(double x, double y, double size) {
		return new Point[]{new Point(x, y), new Point(x + size, y), new Point(x + size, y + size), new Point(x, y + size)};
	}

	@Test
	@DisplayName("Вырожденный бокс (нулевая ширина) возвращает null")
	void degenerateBoxReturnsNull() {
		Mat image = solidImage(100, 100);
		try {
			Point[] degenerate = new Point[]{new Point(10, 10), new Point(10, 10), new Point(10, 10), new Point(10, 10)};
			assertNull(BoxCropper.crop(image, degenerate));
		} finally {
			image.release();
		}
	}

	@Test
	@DisplayName("Валидный квадратный бокс возвращает непустой Mat")
	void validBoxReturnsCrop() {
		Mat image = solidImage(100, 100);
		try {
			Mat crop = BoxCropper.crop(image, box(10, 10, 50));
			try {
				assertNotNull(crop);
				org.junit.jupiter.api.Assertions.assertTrue(crop.rows() > 0 && crop.cols() > 0);
			} finally {
				if (crop != null)
					crop.release();
			}
		} finally {
			image.release();
		}
	}

	@Test
	@DisplayName("Вертикальный текст (высокий бокс) разворачивается на 90°")
	void verticalTextIsRotated() {
		Mat image = solidImage(200, 200);
		try {
			Point[] tall = new Point[]{new Point(10, 10), new Point(30, 10), new Point(30, 110), new Point(10, 110)};
			Mat crop = BoxCropper.crop(image, tall);
			try {
				assertNotNull(crop);
				org.junit.jupiter.api.Assertions.assertTrue(crop.cols() >= crop.rows());
			} finally {
				if (crop != null)
					crop.release();
			}
		} finally {
			image.release();
		}
	}
}
