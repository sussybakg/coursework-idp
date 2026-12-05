package org.coursework.processing.ocr.text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.util.Bounds;

public final class LineAssembler {
	private static final double MIN_ROW_OVERLAP = 0.5;
	private static final double COLUMN_GAP_IN_LINE_HEIGHTS = 2.5;
	private static final double DEFAULT_LINE_HEIGHT = 20;
	private static final double SAME_PARAGRAPH_GAP_IN_LINE_HEIGHTS = 0.8;
	private static final double PARAGRAPH_GAP_IN_LINE_HEIGHTS = 1.2;
	private static final String COLUMN_SEPARATOR = " | ";
	private static final String WORD_SEPARATOR = " ";

	private LineAssembler() {
	}

	private record Fragment(double left, double right, double top, double bottom, String text) {
		static Fragment of(Line line) {
			Bounds bounds = Bounds.of(line.box());
			return new Fragment(bounds.minX(), bounds.maxX(), bounds.minY(), bounds.maxY(), line.text().strip());
		}

		double height() {
			return bottom - top;
		}

		double centerY() {
			return (top + bottom) / 2;
		}
	}

	private static final class Row {
		private final List<Fragment> fragments = new ArrayList<>();
		private double top;
		private double bottom;

		Row(Fragment first) {
			fragments.add(first);
			top = first.top();
			bottom = first.bottom();
		}

		double top() {
			return top;
		}

		double bottom() {
			return bottom;
		}

		double height() {
			return bottom - top;
		}

		boolean accepts(Fragment fragment) {
			double overlap = Math.min(bottom, fragment.bottom()) - Math.max(top, fragment.top());
			double smallerHeight = Math.min(bottom - top, fragment.height());
			return smallerHeight > 0 && overlap / smallerHeight >= MIN_ROW_OVERLAP;
		}

		void add(Fragment fragment) {
			fragments.add(fragment);
			top = Math.min(top, fragment.top());
			bottom = Math.max(bottom, fragment.bottom());
		}

		String toText() {
			fragments.sort(Comparator.comparingDouble(Fragment::left));
			double lineHeight = fragments.stream().mapToDouble(Fragment::height).average().orElse(DEFAULT_LINE_HEIGHT);
			StringBuilder text = new StringBuilder();
			Fragment previous = null;
			for (Fragment fragment : fragments) {
				if (previous != null) {
					boolean columnBreak = fragment.left() - previous.right() > COLUMN_GAP_IN_LINE_HEIGHTS * lineHeight;
					text.append(columnBreak ? COLUMN_SEPARATOR : WORD_SEPARATOR);
				}
				text.append(fragment.text());
				previous = fragment;
			}
			return text.toString();
		}
	}

	public static String assemble(List<Line> lines) {
		List<Row> rows = groupIntoRows(lines);
		StringBuilder page = new StringBuilder();
		Row previous = null;
		String previousText = "";
		for (Row row : rows) {
			String text = row.toText();
			if (previous == null) {
				page.append(text);
			} else if (continuesParagraph(previous, previousText, row, text)) {
				if (previousText.endsWith("-")) {
					page.setLength(page.length() - 1);
				} else {
					page.append(' ');
				}
				page.append(text);
			} else {
				page.append('\n');
				if (row.top() - previous.bottom() > PARAGRAPH_GAP_IN_LINE_HEIGHTS * previous.height()) {
					page.append('\n');
				}
				page.append(text);
			}
			previous = row;
			previousText = text;
		}
		return page.isEmpty() ? "" : page.append('\n').toString();
	}

	private static boolean continuesParagraph(Row previous, String previousText, Row next, String nextText) {
		if (previousText.contains(COLUMN_SEPARATOR) || nextText.contains(COLUMN_SEPARATOR) || previousText.isBlank() || nextText.isBlank()) {
			return false;
		}
		if (next.top() - previous.bottom() > SAME_PARAGRAPH_GAP_IN_LINE_HEIGHTS * previous.height()) {
			return false;
		}
		char last = previousText.charAt(previousText.length() - 1);
		if (".!?:;".indexOf(last) >= 0) {
			return false;
		}
		return Character.isLowerCase(nextText.charAt(0)) || last == '-' || last == ',';
	}

	private static List<Row> groupIntoRows(List<Line> lines) {
		List<Fragment> fragments = new ArrayList<>(lines.stream().map(Fragment::of).toList());
		fragments.sort(Comparator.comparingDouble(Fragment::centerY));

		List<Row> rows = new ArrayList<>();
		for (Fragment fragment : fragments) {
			Row last = rows.isEmpty() ? null : rows.get(rows.size() - 1);
			if (last != null && last.accepts(fragment)) {
				last.add(fragment);
			} else {
				rows.add(new Row(fragment));
			}
		}
		return rows;
	}
}
