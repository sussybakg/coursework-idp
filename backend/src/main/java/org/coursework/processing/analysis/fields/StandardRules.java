package org.coursework.processing.analysis.fields;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class StandardRules {
	private static final int IGNORE_CASE = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
	private static final String DASH = "[-–—]";
	private static final String MONTH_NAMES = "января|февраля|марта|апреля|мая|июня|июля|августа|сентября|октября|ноября|декабря";
	private static final Map<String, Integer> MONTHS = Map.ofEntries(Map.entry("января", 1), Map.entry("февраля", 2), Map.entry("марта", 3),
	    Map.entry("апреля", 4), Map.entry("мая", 5), Map.entry("июня", 6), Map.entry("июля", 7), Map.entry("августа", 8), Map.entry("сентября", 9),
	    Map.entry("октября", 10), Map.entry("ноября", 11), Map.entry("декабря", 12));

	private StandardRules() {
	}

	public static List<FieldRule> all() {
		return List.of(date(), rangeStartDate(), verbalDate(), amount(), inn(), documentNumber());
	}

	private static FieldRule date() {
		Pattern pattern = Pattern.compile("(?<![\\d.])(?:\\d{1,2}\\s*" + DASH + "\\s*)?(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})(?!\\d)");
		return new FieldRule(FieldType.DATE, pattern, m -> isoDate(m.group(3), Integer.parseInt(m.group(2)), m.group(1)));
	}

	private static FieldRule rangeStartDate() {
		Pattern pattern = Pattern.compile("(?<![\\d.])(\\d{1,2})\\s*" + DASH + "\\s*\\d{1,2}\\.(\\d{1,2})\\.(\\d{4})(?!\\d)");
		return new FieldRule(FieldType.DATE, pattern, m -> isoDate(m.group(3), Integer.parseInt(m.group(2)), m.group(1)));
	}

	private static FieldRule verbalDate() {
		Pattern pattern = Pattern.compile("[«\"]?(\\d{1,2})[»\"]?\\s+(" + MONTH_NAMES + ")\\s+(\\d{4})", IGNORE_CASE);
		return new FieldRule(FieldType.DATE, pattern, m -> isoDate(m.group(3), MONTHS.get(m.group(2).toLowerCase()), m.group(1)));
	}

	private static String isoDate(String year, int month, String day) {
		try {
			int y = Integer.parseInt(year);
			if (y < 1900 || y > 2100)
				return null;
			return LocalDate.of(y, month, Integer.parseInt(day)).toString();
		} catch (DateTimeException | NumberFormatException e) {
			return null;
		}
	}

	private static FieldRule amount() {
		Pattern pattern = Pattern.compile(
		    "(?<![\\d.,])(\\d{1,3}(?:[ \\u00A0]\\d{3})+|\\d+)(?:[.,](\\d{1,2}))?(?:\\s*\\([^)]{0,80}\\))?\\s*(?:руб(?:л[ьяей]*|\\.)?|₽|р\\.)", IGNORE_CASE);
		return new FieldRule(FieldType.AMOUNT, pattern, m -> {
			String whole = m.group(1).replaceAll("[ \\u00A0]", "");
			String fraction = m.group(2) == null ? "00" : (m.group(2) + "0").substring(0, 2);
			return new BigDecimal(whole + "." + fraction).toPlainString();
		});
	}

	private static FieldRule inn() {
		Pattern pattern = Pattern.compile("ИНН[^\\d\\n]{0,12}(\\d{12}|\\d{10})(?!\\d)", IGNORE_CASE);
		return new FieldRule(FieldType.INN, pattern, m -> InnChecker.isValid(m.group(1)) ? m.group(1) : null);
	}

	private static FieldRule documentNumber() {
		Pattern pattern = Pattern.compile("№\\s*([\\p{L}\\p{N}][\\p{L}\\p{N}/\\-]{0,24})");
		return new FieldRule(FieldType.DOC_NUMBER, pattern, m -> m.group(1).replaceAll("[/\\-]+$", ""));
	}
}
