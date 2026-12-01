package org.coursework.processing.analysis.fields;

import java.util.regex.Pattern;

final class LabelFinder {
	private static final int MAX_LABEL = 60;
	private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[\\s:=\\-–—|.]+$");
	private static final Pattern CELL_SEPARATOR = Pattern.compile("\\||\\t| {2,}");

	private LabelFinder() {
	}

	static String find(String text, int start, int from) {
		int lineStart = text.lastIndexOf('\n', start - 1) + 1;
		String before = text.substring(Math.max(from, lineStart), start);
		String cleaned = TRAILING_PUNCTUATION.matcher(before).replaceAll("");
		if (!cleaned.isBlank()) {
			String[] cells = CELL_SEPARATOR.split(cleaned);
			return clip(cells[cells.length - 1].strip());
		}
		return clip(lineAbove(text, lineStart));
	}

	private static String lineAbove(String text, int lineStart) {
		int end = lineStart - 1;
		while (end >= 0) {
			int begin = text.lastIndexOf('\n', end - 1) + 1;
			String line = text.substring(begin, end).strip();
			if (!line.isEmpty()) {
				boolean isLabel = line.length() <= MAX_LABEL && line.chars().noneMatch(Character::isDigit);
				return isLabel ? TRAILING_PUNCTUATION.matcher(line).replaceAll("") : "";
			}
			end = begin - 1;
		}
		return "";
	}

	private static String clip(String label) {
		return label.length() <= MAX_LABEL ? label : label.substring(label.length() - MAX_LABEL).strip();
	}
}
