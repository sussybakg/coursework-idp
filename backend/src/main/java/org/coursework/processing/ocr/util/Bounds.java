package org.coursework.processing.ocr.util;

import org.opencv.core.Point;

public record Bounds(double minX, double minY, double maxX, double maxY) {
	public static Bounds of(Point[] points) {
		double minX = Double.POSITIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		for (Point p : points) {
			minX = Math.min(minX, p.x);
			maxX = Math.max(maxX, p.x);
			minY = Math.min(minY, p.y);
			maxY = Math.max(maxY, p.y);
		}
		return new Bounds(minX, minY, maxX, maxY);
	}

	public double height() {
		return maxY - minY;
	}

	public double centerY() {
		return (minY + maxY) / 2;
	}
}
