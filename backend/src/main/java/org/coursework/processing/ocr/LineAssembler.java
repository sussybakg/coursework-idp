package org.coursework.processing.ocr;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.opencv.core.Point;

/** Склеивает боксы детектора в визуальные строки страницы. */
public final class LineAssembler {
	private static final double ROW_OVERLAP = 0.5;   // доля высоты, на которую боксы должны перекрыться по Y
	private static final double TAB_GAP = 2.5;       // разрыв > 2.5 высот строки считаем границей колонки
	private static final String TAB = " | ";

	private LineAssembler() {
	}

	private record Item(double x0, double x1, double y0, double y1, String text) {
		double h() { return y1 - y0; }
	}

	public static String assemble(List<Line> lines) {
		List<Item> items = new ArrayList<>();
		for (Line l : lines) {
			double x0 = 1e9, x1 = -1, y0 = 1e9, y1 = -1;
			for (Point p : l.box()) {
				x0 = Math.min(x0, p.x); x1 = Math.max(x1, p.x);
				y0 = Math.min(y0, p.y); y1 = Math.max(y1, p.y);
			}
			items.add(new Item(x0, x1, y0, y1, l.text().strip()));
		}
		items.sort(Comparator.comparingDouble(i -> (i.y0() + i.y1()) / 2));

		List<List<Item>> rows = new ArrayList<>();
		double rowTop = 0, rowBottom = 0;
		for (Item it : items) {
			if (!rows.isEmpty()) {
				double overlap = Math.min(rowBottom, it.y1()) - Math.max(rowTop, it.y0());
				double minH = Math.min(rowBottom - rowTop, it.h());
				if (minH > 0 && overlap / minH >= ROW_OVERLAP) {
					rows.get(rows.size() - 1).add(it);
					rowTop = Math.min(rowTop, it.y0());
					rowBottom = Math.max(rowBottom, it.y1());
					continue;
				}
			}
			rows.add(new ArrayList<>(List.of(it)));
			rowTop = it.y0();
			rowBottom = it.y1();
		}

		StringBuilder out = new StringBuilder();
		for (List<Item> row : rows) {
			row.sort(Comparator.comparingDouble(Item::x0));
			double h = row.stream().mapToDouble(Item::h).average().orElse(20);
			StringBuilder sb = new StringBuilder();
			Item prev = null;
			for (Item it : row) {
				if (prev != null) {
					double gap = it.x0() - prev.x1();
					sb.append(gap > TAB_GAP * h ? TAB : " ");
				}
				sb.append(it.text());
				prev = it;
			}
			out.append(sb).append('\n');
		}
		return out.toString();
	}
}
