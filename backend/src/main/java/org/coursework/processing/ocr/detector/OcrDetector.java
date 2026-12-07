package org.coursework.processing.ocr.detector;

import static org.coursework.processing.ocr.util.Geometry.clamp;

import java.util.ArrayList;
import java.util.List;
import nu.pattern.OpenCV;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.util.Bounds;
import org.coursework.processing.ocr.util.Geometry;
import org.coursework.processing.ocr.util.ImageConverter;
import org.coursework.processing.ocr.util.Normalization;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.RotatedRect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.coursework.processing.ocr.util.OnnxModel;

public class OcrDetector {
	static {
		OpenCV.loadLocally();
	}

	private static final int SIZE_STEP = 32;
	private static final double BINARY_MAX = 255;
	private static final int UNCLIPPED_MIN_SIZE_MARGIN = 2;

	private final OnnxModel model;
	private final Normalization normalization;
	private final int maxSide;
	private final double binaryThreshold;
	private final double boxThreshold;
	private final double unclipRatio;
	private final double minBoxSize;
	private final int maxCandidates;

	public OcrDetector(OnnxModel model, Normalization normalization, OcrSettings settings) {
		this.model = model;
		this.normalization = normalization;
		this.maxSide = settings.detMaxSide();
		this.binaryThreshold = settings.detThresh();
		this.boxThreshold = settings.boxThresh();
		this.unclipRatio = settings.unclipRatio();
		this.minBoxSize = settings.minSize();
		this.maxCandidates = settings.maxCandidates();
	}

	public List<Point[]> detect(Mat image) {
		Size inputSize = inputSizeFor(image);
		float[][] probabilities = predict(image, inputSize);
		List<Point[]> boxes = findBoxes(probabilities, image.cols(), image.rows());
		ReadingOrder.sort(boxes);
		return boxes;
	}

	private Size inputSizeFor(Mat image) {
		double scale = Math.min(1.0, maxSide / (double) Math.max(image.rows(), image.cols()));
		return new Size(roundToStep(image.cols() * scale), roundToStep(image.rows() * scale));
	}

	private static int roundToStep(double side) {
		return Math.max(SIZE_STEP, (int) Math.round(side / SIZE_STEP) * SIZE_STEP);
	}

	private float[][] predict(Mat image, Size inputSize) {
		int width = (int) inputSize.width;
		int height = (int) inputSize.height;
		Mat resized = new Mat();
		float[] input;
		try {
			Imgproc.resize(image, resized, inputSize);
			input = ImageConverter.toChw(resized, normalization, width);
		} finally {
			resized.release();
		}
		return ((float[][][][]) model.run(input, 1, 3, height, width))[0][0];
	}

	private List<Point[]> findBoxes(float[][] probabilities, int imageWidth, int imageHeight) {
		int mapHeight = probabilities.length;
		int mapWidth = probabilities[0].length;

		Mat probabilityMap = toMat(probabilities);
		Mat binary = new Mat();
		Mat binary8 = new Mat();
		Mat hierarchy = new Mat();
		List<MatOfPoint> contours = new ArrayList<>();
		try {
			Imgproc.threshold(probabilityMap, binary, binaryThreshold, BINARY_MAX, Imgproc.THRESH_BINARY);
			binary.convertTo(binary8, CvType.CV_8UC1);
			Imgproc.findContours(binary8, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);

			List<Point[]> boxes = new ArrayList<>();
			for (MatOfPoint contour : contours.subList(0, Math.min(contours.size(), maxCandidates))) {
				Point[] box = toBox(contour, probabilityMap);
				if (box != null) {
					scaleToImage(box, mapWidth, mapHeight, imageWidth, imageHeight);
					boxes.add(box);
				}
			}
			return boxes;
		} finally {
			probabilityMap.release();
			binary.release();
			binary8.release();
			hierarchy.release();
			contours.forEach(MatOfPoint::release);
		}
	}

	private static Mat toMat(float[][] values) {
		int rows = values.length;
		int cols = values[0].length;
		float[] flat = new float[rows * cols];
		for (int y = 0; y < rows; y++) {
			System.arraycopy(values[y], 0, flat, y * cols, cols);
		}
		Mat mat = new Mat(rows, cols, CvType.CV_32FC1);
		mat.put(0, 0, flat);
		return mat;
	}

	private Point[] toBox(MatOfPoint contour, Mat probabilityMap) {
		RotatedRect rect = minAreaRect(contour);
		if (Math.min(rect.size.width, rect.size.height) < minBoxSize) {
			return null;
		}
		if (meanProbability(probabilityMap, Geometry.orderedCorners(rect)) < boxThreshold) {
			return null;
		}
		RotatedRect unclipped = unclip(rect);
		if (Math.min(unclipped.size.width, unclipped.size.height) < minBoxSize + UNCLIPPED_MIN_SIZE_MARGIN) {
			return null;
		}
		return Geometry.orderedCorners(unclipped);
	}

	private static RotatedRect minAreaRect(MatOfPoint contour) {
		MatOfPoint2f points = new MatOfPoint2f(contour.toArray());
		try {
			return Imgproc.minAreaRect(points);
		} finally {
			points.release();
		}
	}

	private RotatedRect unclip(RotatedRect rect) {
		double offset = rect.size.area() * unclipRatio / (2 * (rect.size.width + rect.size.height));
		Size grown = new Size(rect.size.width + 2 * offset, rect.size.height + 2 * offset);
		return new RotatedRect(rect.center, grown, rect.angle);
	}

	private static void scaleToImage(Point[] box, int mapWidth, int mapHeight, int imageWidth, int imageHeight) {
		for (Point p : box) {
			p.x = clamp(p.x * imageWidth / (double) mapWidth, 0, imageWidth);
			p.y = clamp(p.y * imageHeight / (double) mapHeight, 0, imageHeight);
		}
	}

	private static float meanProbability(Mat probabilityMap, Point[] corners) {
		int mapWidth = probabilityMap.cols();
		int mapHeight = probabilityMap.rows();
		Bounds bounds = Bounds.of(corners);
		int x0 = (int) clamp(Math.floor(bounds.minX()), 0, mapWidth - 1);
		int x1 = (int) clamp(Math.ceil(bounds.maxX()), 0, mapWidth - 1);
		int y0 = (int) clamp(Math.floor(bounds.minY()), 0, mapHeight - 1);
		int y1 = (int) clamp(Math.ceil(bounds.maxY()), 0, mapHeight - 1);

		Point[] shifted = new Point[corners.length];
		for (int i = 0; i < corners.length; i++) {
			shifted[i] = new Point(corners[i].x - x0, corners[i].y - y0);
		}
		Mat mask = Mat.zeros(y1 - y0 + 1, x1 - x0 + 1, CvType.CV_8UC1);
		MatOfPoint polygon = new MatOfPoint(shifted);
		Mat region = probabilityMap.submat(new Rect(x0, y0, x1 - x0 + 1, y1 - y0 + 1));
		try {
			Imgproc.fillPoly(mask, List.of(polygon), new Scalar(1));
			return (float) Core.mean(region, mask).val[0];
		} finally {
			mask.release();
			polygon.release();
			region.release();
		}
	}
}
