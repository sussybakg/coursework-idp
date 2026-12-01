package org.coursework.processing.ocr.detector;

import java.util.Comparator;
import java.util.List;
import org.coursework.processing.ocr.util.Geometry;
import org.opencv.core.Point;

public final class ReadingOrder {
	private static final double SAME_ROW_TOLERANCE = 10;

	private ReadingOrder() {
	}

	public static void sort(List<Point[]> boxes) {
		boxes.sort(Comparator.<Point[]>comparingDouble(ReadingOrder::top).thenComparingDouble(ReadingOrder::left));
		for (int i = 1; i < boxes.size(); i++) {
			for (int j = i; j > 0 && isLeftOfInSameRow(boxes.get(j), boxes.get(j - 1)); j--) {
				Point[] moved = boxes.get(j);
				boxes.set(j, boxes.get(j - 1));
				boxes.set(j - 1, moved);
			}
		}
	}

	private static boolean isLeftOfInSameRow(Point[] box, Point[] other) {
		return Math.abs(top(box) - top(other)) < SAME_ROW_TOLERANCE && left(box) < left(other);
	}

	private static double top(Point[] box) {
		return box[Geometry.TOP_LEFT].y;
	}

	private static double left(Point[] box) {
		return box[Geometry.TOP_LEFT].x;
	}
}
