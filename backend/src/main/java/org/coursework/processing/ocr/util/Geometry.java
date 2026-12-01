package org.coursework.processing.ocr.util;

import org.opencv.core.Point;
import org.opencv.core.RotatedRect;

public final class Geometry {
	public static final int TOP_LEFT = 0;
	public static final int TOP_RIGHT = 1;
	public static final int BOTTOM_RIGHT = 2;
	public static final int BOTTOM_LEFT = 3;

	private Geometry() {
	}

	public static double distance(Point a, Point b) {
		return Math.hypot(a.x - b.x, a.y - b.y);
	}

	public static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	public static Point[] orderedCorners(RotatedRect rect) {
		Point[] corners = new Point[4];
		rect.points(corners);

		Point topLeft = corners[0];
		Point bottomRight = corners[0];
		Point topRight = corners[0];
		Point bottomLeft = corners[0];
		for (Point p : corners) {
			if (p.x + p.y < topLeft.x + topLeft.y) {
				topLeft = p;
			}
			if (p.x + p.y > bottomRight.x + bottomRight.y) {
				bottomRight = p;
			}
			if (p.y - p.x < topRight.y - topRight.x) {
				topRight = p;
			}
			if (p.y - p.x > bottomLeft.y - bottomLeft.x) {
				bottomLeft = p;
			}
		}
		return new Point[]{copy(topLeft), copy(topRight), copy(bottomRight), copy(bottomLeft)};
	}

	private static Point copy(Point p) {
		return new Point(p.x, p.y);
	}
}
