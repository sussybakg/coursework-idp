package org.coursework.processing.ocr.text;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextCleaner {
	private static final String LATIN_LOOKALIKES = "AaBCcEeHKMOoPpTXxyY";
	private static final String CYRILLIC_LOOKALIKES = "АаВСсЕеНКМОоРрТХхуУ";

	private static final Map<Character, Character> DIGIT_LOOKALIKES = Map.ofEntries(
		Map.entry('О', '0'), Map.entry('о', '0'), Map.entry('O', '0'), Map.entry('o', '0'),
		Map.entry('З', '3'), Map.entry('з', '3'), Map.entry('S', '5'), Map.entry('s', '5'));

	private static final Pattern LEGAL_FORM = Pattern.compile("(?<![\\p{L}\\d])[OОоo0][OОоo0][OОоo0](?=\\s*[«\"“])");
	private static final Pattern RUBLES = Pattern.compile("(?<=\\d)\\s*(?:ВУ№?|р[уyv][б6]\\.?|py[б6]\\.?|ру6\\.?)(?![\\p{L}\\d])", Pattern.CASE_INSENSITIVE);
	private static final Pattern WORD = Pattern.compile("[\\p{L}]+");
	private static final Pattern NUMBER_WITH_LOOKALIKES = Pattern.compile("(?<![\\p{L}\\d])[\\dOОоoЗзSsБб]{2,}(?:[.,][\\dOОоoЗзSs]{1,2})?(?![\\p{L}\\d])");
	private static final Pattern SPACE_BEFORE_PUNCTUATION = Pattern.compile("\\s+([,.;:])");
	private static final Pattern REPEATED_SPACES = Pattern.compile("[ \\t]{2,}");

	private static final Pattern INVISIBLE = Pattern.compile("[\\u00AD\\u200B-\\u200F\\u2060\\uFEFF\\p{Cc}&&[^\\t]]");
	private static final Pattern EDGE_SEPARATORS = Pattern.compile("^(?:\\s*\\|\\s*)+|(?:\\s*\\|\\s*)+$");

	private TextCleaner() {
	}

	public static String cleanLines(String text) {
		StringBuilder result = new StringBuilder();
		boolean blankPending = false;
		for (String raw : text.split("\n", -1)) {
			String line = clean(INVISIBLE.matcher(raw).replaceAll(""));
			line = EDGE_SEPARATORS.matcher(line).replaceAll("");
			if (line.isEmpty()) {
				blankPending = result.length() > 0;
				continue;
			}
			if (isNoise(line)) {
				continue;
			}
			if (result.length() > 0) {
				result.append(blankPending ? "\n\n" : "\n");
			}
			blankPending = false;
			result.append(line);
		}
		return result.isEmpty() ? "" : result.append('\n').toString();
	}

	private static boolean isNoise(String line) {
		long meaningful = line.chars().filter(Character::isLetterOrDigit).count();
		return meaningful == 0 || meaningful == 1 && line.length() <= 3;
	}

	public static String clean(String line) {
		String text = line.strip();
		text = LEGAL_FORM.matcher(text).replaceAll("ООО");
		text = WORD.matcher(text).replaceAll(match -> Matcher.quoteReplacement(fixMixedAlphabets(match.group())));
		text = NUMBER_WITH_LOOKALIKES.matcher(text).replaceAll(match -> Matcher.quoteReplacement(fixNumber(match.group())));
		text = RUBLES.matcher(text).replaceAll(" руб.");
		text = SPACE_BEFORE_PUNCTUATION.matcher(text).replaceAll("$1");
		return REPEATED_SPACES.matcher(text).replaceAll(" ");
	}

	private static String fixMixedAlphabets(String word) {
		int cyrillic = 0;
		int latin = 0;
		for (char c : word.toCharArray()) {
			if (isCyrillic(c)) {
				cyrillic++;
			} else if (c < 128) {
				latin++;
			}
		}
		if (cyrillic == 0 || latin == 0 || cyrillic < latin) {
			return word;
		}

		StringBuilder fixed = new StringBuilder();
		for (char c : word.toCharArray()) {
			int index = LATIN_LOOKALIKES.indexOf(c);
			fixed.append(index >= 0 ? CYRILLIC_LOOKALIKES.charAt(index) : c);
		}
		return fixed.toString();
	}

	private static boolean isCyrillic(char c) {
		return c >= 'А' && c <= 'я' || c == 'ё' || c == 'Ё';
	}

	private static String fixNumber(String token) {
		long digits = token.chars().filter(Character::isDigit).count();
		int symbols = token.replaceAll("[.,]", "").length();
		boolean mostlyDigits = digits > 0 && digits * 2 >= symbols - 1;
		if (!mostlyDigits) {
			return token;
		}

		StringBuilder fixed = new StringBuilder();
		for (char c : token.toCharArray()) {
			fixed.append(DIGIT_LOOKALIKES.getOrDefault(c, c));
		}
		return fixed.toString();
	}
}
