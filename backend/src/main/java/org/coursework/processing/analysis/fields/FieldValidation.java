package org.coursework.processing.analysis.fields;

import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Checks both raw candidates (even those discarded by extraction) and
 * normalized fields.
 */
public final class FieldValidation {
	private static final Pattern TAX = Pattern.compile("(?iuU)\\b(ИНН|КПП)\\s*[:№-]?\\s*([0-9][0-9A-Za-z]*)");
	private static final Pattern DATE = Pattern.compile("(?<![0-9])([0-9]{1,2})[./-]([0-9]{1,2})[./-]([0-9]{4})(?![0-9])");
	private FieldValidation() {
	}



	public static org.coursework.network.protocol.DocumentResults.ValidationResult check(String text, List<ExtractedField> fields) {
		var issues = new ArrayList<String>();
		var tax = TAX.matcher(text);
		while (tax.find() && issues.size() < 100) {
			String value = tax.group(2);
			if ("ИНН".equalsIgnoreCase(tax.group(1))) {
				if (!InnChecker.isValid(value))
					issues.add("ИНН " + value + ". Проверьте длину и контрольные цифры");
			} else if (!value.matches("[0-9]{4}[0-9A-Za-z]{2}[0-9]{3}")) {
				issues.add("КПП " + value + ". Неверный формат");
			}
		}
		var unp = UnpChecker.CANDIDATE.matcher(text);
		while (unp.find() && issues.size() < 100) {
			String value = unp.group(1);
			if (!UnpChecker.isValid(value))
				issues.add("УНП " + value + ". Проверьте длину и контрольную цифру");
		}
		var dates = DATE.matcher(text);
		while (dates.find() && issues.size() < 100) {
			try {
				LocalDate.of(Integer.parseInt(dates.group(3)), Integer.parseInt(dates.group(2)), Integer.parseInt(dates.group(1)));
			} catch (DateTimeException ex) {
				issues.add("Не существует даты " + dates.group());
			}
		}
		for (var field : fields) {
			if (issues.size() >= 100)
				break;
			if (field.type() == FieldType.INN_UNVERIFIED && issues.stream().noneMatch(s -> s.contains(field.value())))
				issues.add("ИНН " + field.value() + ". Неверная контрольная цифра");
			if (field.type() == FieldType.UNP_UNVERIFIED && issues.stream().noneMatch(s -> s.startsWith("УНП " + field.value() + ".")))
				issues.add("УНП " + field.value() + ". Неверная контрольная цифра");
			if (field.type() == FieldType.AMOUNT && new java.math.BigDecimal(field.value()).signum() == 0)
				issues.add("Нулевая сумма. Сверьте с оригиналом");
		}
		if (fields.isEmpty())
			issues.add("Реквизиты не найдены. Проверьте текст документа.");
		return new org.coursework.network.protocol.DocumentResults.ValidationResult(fields.size(), List.copyOf(issues));
	}
}
