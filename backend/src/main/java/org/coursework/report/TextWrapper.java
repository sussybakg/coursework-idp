package org.coursework.report;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

final class TextWrapper {
	private TextWrapper() {
	}

	static List<String> wrap(String paragraph, double maxWidth, ToDoubleFunction<String> width) {
		List<String> lines = new ArrayList<>();
		String text = paragraph.strip();
		if (text.isEmpty()) {
			lines.add("");
			return lines;
		}
		StringBuilder current = new StringBuilder();
		for (String word : text.split(" +")) {
			if (width.applyAsDouble(word) > maxWidth) {
				flush(lines, current);
				splitLongWord(word, maxWidth, width, lines, current);
				continue;
			}
			String candidate = current.isEmpty() ? word : current + " " + word;
			if (width.applyAsDouble(candidate) <= maxWidth) {
				current.setLength(0);
				current.append(candidate);
			} else {
				flush(lines, current);
				current.append(word);
			}
		}
		flush(lines, current);
		return lines;
	}

	private static void splitLongWord(String word, double maxWidth, ToDoubleFunction<String> width, List<String> lines, StringBuilder current) {
		int start = 0;
		while (start < word.length()) {
			int end = start + 1;
			while (end < word.length() && width.applyAsDouble(word.substring(start, end + 1)) <= maxWidth) {
				end++;
			}
			if (end < word.length() && Character.isLowSurrogate(word.charAt(end))) {
				end++;
            }
			String piece = word.substring(start, end);
			start = end;
			if (start < word.length()) {
				lines.add(piece);
			} else {
				current.append(piece);
            }
		}
	}

	private static void flush(List<String> lines, StringBuilder current) {
		if (!current.isEmpty()) {
			lines.add(current.toString());
			current.setLength(0);
		}
	}
}
