package org.coursework.document.processing.analysis;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class StandardRules {
    private StandardRules() {}

    private static final int I = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    private static final Map<String, Integer> MONTHS = Map.ofEntries(
            Map.entry("января", 1), Map.entry("февраля", 2), Map.entry("марта", 3), Map.entry("апреля", 4),
            Map.entry("мая", 5), Map.entry("июня", 6), Map.entry("июля", 7), Map.entry("августа", 8),
            Map.entry("сентября", 9), Map.entry("октября", 10), Map.entry("ноября", 11), Map.entry("декабря", 12));

    public static List<FieldRule> all() {
        return List.of(numericDate(), verbalDate(), amount(), inn(), documentNumber());
    }

    private static FieldRule numericDate() {
        return new FieldRule(FieldType.DATE,
                Pattern.compile("(?<!\\d)(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})(?!\\d)"),
                m -> isoDate(m.group(3), Integer.parseInt(m.group(2)), m.group(1)));
    }

    private static FieldRule verbalDate() {
        return new FieldRule(FieldType.DATE,
                Pattern.compile("[«\"]?(\\d{1,2})[»\"]?\\s+(января|февраля|марта|апреля|мая|июня|июля|августа|сентября|октября|ноября|декабря)\\s+(\\d{4})", I),
                m -> isoDate(m.group(3), MONTHS.get(m.group(2).toLowerCase()), m.group(1)));
    }

    private static String isoDate(String year, int month, String day) {
        try {
            int y = Integer.parseInt(year);
            if (y < 1900 || y > 2100) return null;
            return LocalDate.of(y, month, Integer.parseInt(day)).toString();
        } catch (DateTimeException | NumberFormatException e) {
            return null;
        }
    }

    private static FieldRule amount() {
        return new FieldRule(FieldType.AMOUNT,
                Pattern.compile("(?<![\\d.,])(\\d{1,3}(?:[ \\u00A0]\\d{3})+|\\d+)(?:[.,](\\d{1,2}))?(?:\\s*\\([^)]{0,80}\\))?\\s*(?:руб(?:л[ьяей]*|\\.)?|₽|р\\.)", I),
                m -> {
                    String whole = m.group(1).replaceAll("[ \\u00A0]", "");
                    String frac = m.group(2) == null ? "00" : (m.group(2) + "0").substring(0, 2);
                    return new BigDecimal(whole + "." + frac).toPlainString();
                });
    }

    private static FieldRule inn() {
        return new FieldRule(FieldType.INN,
                Pattern.compile("ИНН[^\\d\\n]{0,12}(\\d{12}|\\d{10})(?!\\d)", I),
                m -> InnChecker.isValid(m.group(1)) ? m.group(1) : null);
    }

    private static FieldRule documentNumber() {
        return new FieldRule(FieldType.DOC_NUMBER,
                Pattern.compile("№\\s*([\\p{L}\\p{N}][\\p{L}\\p{N}/\\-]{0,24})"),
                m -> m.group(1).replaceAll("[/\\-]+$", ""));
    }
}

