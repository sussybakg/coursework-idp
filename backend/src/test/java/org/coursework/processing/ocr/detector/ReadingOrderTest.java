package org.coursework.processing.ocr.detector;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.coursework.processing.ocr.util.Geometry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opencv.core.Point;

@DisplayName("Порядок обхода боксов OCR")
class ReadingOrderTest {

	private static Point[] box(double x, double y) {
		return new Point[]{new Point(x, y), new Point(x + 100, y), new Point(x + 100, y + 20), new Point(x, y + 20)};
	}

	private static List<Double> xs(List<Point[]> boxes) {
		return boxes.stream().map(b -> b[Geometry.TOP_LEFT].x).collect(Collectors.toList());
	}

	private static List<Double> ys(List<Point[]> boxes) {
		return boxes.stream().map(b -> b[Geometry.TOP_LEFT].y).collect(Collectors.toList());
	}

	@Test
	@DisplayName("Пустой список не падает")
	void emptyList() {
		List<Point[]> boxes = new ArrayList<>();
		ReadingOrder.sort(boxes);
		assertEquals(0, boxes.size());
	}

	@Test
	@DisplayName("Один бокс остаётся на месте")
	void singleBox() {
		List<Point[]> boxes = new ArrayList<>();
		boxes.add(box(10, 10));
		ReadingOrder.sort(boxes);
		assertEquals(1, boxes.size());
		assertEquals(10.0, boxes.get(0)[Geometry.TOP_LEFT].x);
	}

	@Test
	@DisplayName("Сверху-вниз, слева-направо")
	void topDownLeftRight() {
		List<Point[]> boxes = new ArrayList<>(List.of(box(100, 100), box(10, 10), box(200, 10)));
		ReadingOrder.sort(boxes);
		assertEquals(List.of(10.0, 200.0, 100.0), xs(boxes));
		assertEquals(List.of(10.0, 10.0, 100.0), ys(boxes));
	}

	@Test
	@DisplayName("Одна строка — сортировка по x")
	void sameRow() {
		List<Point[]> boxes = new ArrayList<>(List.of(box(300, 50), box(100, 50), box(200, 50)));
		ReadingOrder.sort(boxes);
		assertEquals(List.of(100.0, 200.0, 300.0), xs(boxes));
	}

	@Test
	@DisplayName("Разные строки — сначала по y, потом по x")
	void differentRows() {
		List<Point[]> boxes = new ArrayList<>(List.of(box(10, 100), box(50, 10), box(20, 10), box(30, 100)));
		ReadingOrder.sort(boxes);
		assertEquals(List.of(20.0, 50.0, 10.0, 30.0), xs(boxes));
	}

	@Test
	@DisplayName("Допуск строки: разница y < 10 — одна строка")
	void rowTolerance() {
		List<Point[]> boxes = new ArrayList<>(List.of(box(300, 10), box(100, 14), box(200, 12)));
		ReadingOrder.sort(boxes);
		assertEquals(List.of(100.0, 200.0, 300.0), xs(boxes));
	}
}
