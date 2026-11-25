package org.coursework.processing.ocr;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class TextCleaner {
	private static final String LAT = "AaBCcEeHKMOoPpTXxyY";
	private static final String CYR = "АаВСсЕеНКМОоРрТХхуУ";

	private static final Pattern OPF = Pattern.compile("(?<![\\p{L}\\d])[OОоo0][OОоo0][OОоo0](?=\\s*[«\"“])");
	private static final Pattern RUB = Pattern.compile("(?<=\\d)\\s*(?:ВУ№?|р[уyv][б6]\\.?|py[б6]\\.?|ру6\\.?)(?![\\p{L}\\d])", Pattern.CASE_INSENSITIVE);
	private static final Pattern WORD = Pattern.compile("[\\p{L}]+");
	private static final Pattern DIGITS_WITH_LETTERS = Pattern.compile("(?<![\\p{L}\\d])[\\dOОоoЗзSsБб]{2,}(?:[.,][\\dOОоoЗзSs]{1,2})?(?![\\p{L}\\d])");

	private TextCleaner() {
	}

	public static String cleanLines(String text) {
		return Arrays.stream(text.split("\n", -1)).map(TextCleaner::clean).collect(Collectors.joining("\n"));
	}

	public static String clean(String line) {
		String s = line.strip();
		s = OPF.matcher(s).replaceAll("ООО");
		s = fixMixedAlphabets(s);
		s = fixNumbers(s);
		s = RUB.matcher(s).replaceAll(" руб.");
		s = s.replaceAll("\\s+([,.;:])", "$1").replaceAll("[ \\t]{2,}", " ");
		return s;
	}

	private static String fixMixedAlphabets(String s) {
		Matcher m = WORD.matcher(s);
		StringBuilder out = new StringBuilder();
		while (m.find()) {
			String w = m.group();
			int cyr = 0, lat = 0;
			for (char c : w.toCharArray()) {
				if (c >= 'А' && c <= 'я' || c == 'ё' || c == 'Ё') cyr++;
				else if (c < 128) lat++;
			}
			String r = w;
			if (cyr > 0 && lat > 0) {
				StringBuilder b = new StringBuilder();
				for (char c : w.toCharArray()) {
					int i = LAT.indexOf(c);
					b.append(cyr >= lat && i >= 0 ? CYR.charAt(i) : c);
				}
				r = b.toString();
			}
			m.appendReplacement(out, Matcher.quoteReplacement(r));
		}
		m.appendTail(out);
		return out.toString();
	}

	private static String fixNumbers(String s) {
		Matcher m = DIGITS_WITH_LETTERS.matcher(s);
		StringBuilder out = new StringBuilder();
		while (m.find()) {
			String t = m.group();
			long digits = t.chars().filter(Character::isDigit).count();
			String r = digits >= 1 && digits * 2 >= t.replaceAll("[.,]", "").length() - 1 && digits * 2 >= 2
					? t.replace('О', '0').replace('о', '0').replace('O', '0').replace('o', '0')
							.replace('З', '3').replace('з', '3').replace('S', '5').replace('s', '5')
					: t;
			if (digits == 0) r = t;
			m.appendReplacement(out, Matcher.quoteReplacement(r));
		}
		m.appendTail(out);
		return out.toString();
	}
}
