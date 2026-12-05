package org.coursework.processing.analysis.summary;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class SentenceSplitter {
	private static final int MAX_LENGTH = 500;
	private static final Set<String> ABBREVIATIONS = Set.of("ул", "г", "д", "стр", "кв", "ст", "п", "пп", "т", "руб", "коп", "им", "обл", "тел", "пр", "пер",
	    "корп", "оф", "тыс", "млн", "др", "см", "напр");
	private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+(?=[А-ЯA-Z0-9\"«])");
	private static final Pattern LIST_NUMBER = Pattern.compile("^\\d+(?:\\.\\d+)*\\.?\\s+");
	private static final Pattern SPACES = Pattern.compile("\\s+");
	private static final Pattern CLAUSE_END = Pattern.compile("(?<=[;:])\\s+");

	private SentenceSplitter() {
	}

	static List<String> split(String text) {
		List<String> sentences = new ArrayList<>();
		for (String paragraph : paragraphs(text.replace('ё', 'е').replace('Ё', 'Е'))) {
			splitParagraph(paragraph, sentences);
		}
		return sentences;
	}

	private static List<String> paragraphs(String text) {
		List<String> result = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String raw : text.split("\\R")) {
			String line = SPACES.matcher(raw).replaceAll(" ").trim();
			boolean tableRow = raw.strip().indexOf('\t') >= 0 || raw.contains(" | ");
			if (line.isEmpty() || tableRow) {
				flush(result, current);
			} else if (current.length() > 0 && endsWithSoftHyphen(current) && Character.isLowerCase(line.charAt(0))) {
				current.setLength(current.length() - 1);
				current.append(line);
			} else {
				if (current.length() > 0 && endsSentence(current)) {
					flush(result, current);
				}
				if (current.length() > 0)
					current.append(' ');
				current.append(line);
			}
		}
		flush(result, current);
		return result;
	}

	private static boolean endsWithSoftHyphen(StringBuilder text) {
		return text.charAt(text.length() - 1) == '-';
	}

	private static boolean endsSentence(StringBuilder text) {
		return ".!?:;".indexOf(text.charAt(text.length() - 1)) >= 0;
	}

	private static void flush(List<String> result, StringBuilder current) {
		if (current.length() > 0) {
			result.add(current.toString());
			current.setLength(0);
		}
	}

	private static void splitParagraph(String paragraph, List<String> sentences) {
		Matcher matcher = SENTENCE_END.matcher(paragraph);
		int start = 0;
		while (matcher.find()) {
			String chunk = paragraph.substring(start, matcher.start());
			if (endsWithAbbreviationOrNumber(chunk))
				continue;
			add(chunk, sentences);
			start = matcher.end();
		}
		add(paragraph.substring(start), sentences);
	}

	private static void add(String raw, List<String> sentences) {
		String sentence = LIST_NUMBER.matcher(raw).replaceFirst("").strip();
		if (sentence.isEmpty())
			return;
		if (sentence.length() <= MAX_LENGTH) {
			sentences.add(sentence);
			return;
		}
		for (String clause : CLAUSE_END.split(sentence)) {
			if (!clause.isBlank())
				sentences.add(clause.strip());
		}
	}

	private static boolean endsWithAbbreviationOrNumber(String chunk) {
		if (!chunk.endsWith("."))
			return false;
		String lastToken = chunk.substring(chunk.lastIndexOf(' ') + 1, chunk.length() - 1);
		if (lastToken.matches("\\d+(\\.\\d+)*"))
			return true;
		return ABBREVIATIONS.contains(lastToken.toLowerCase(Locale.ROOT));
	}
}
