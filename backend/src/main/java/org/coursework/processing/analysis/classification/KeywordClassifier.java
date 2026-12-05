package org.coursework.processing.analysis.classification;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.coursework.model.enums.document.DocumentType;
import org.coursework.processing.analysis.fields.ExtractedField;

public class KeywordClassifier implements Classifier {
	private static final int TITLE_CHARS = 300;
	private static final int MAX_COUNT = 3;
	private static final int MIN_SCORE = 4;

	private record Keyword(Pattern pattern, int weight) {
		static Keyword of(String text, int weight) {
			return new Keyword(Pattern.compile("(?<!\\p{L})" + Pattern.quote(text)), weight);
		}

		static Keyword exact(String text, int weight) {
			return new Keyword(Pattern.compile("(?<!\\p{L})" + Pattern.quote(text) + "(?!\\p{L})"), weight);
		}
	}

	private static final Map<DocumentType, List<Keyword>> KEYWORDS = new EnumMap<>(DocumentType.class);

	static {
		KEYWORDS.put(DocumentType.CONTRACT,
		    List.of(Keyword.of("договор", 3), Keyword.of("предмет договор", 3), Keyword.of("стороны", 1), Keyword.of("ответственность сторон", 2),
		        Keyword.of("срок действия", 2), Keyword.of("реквизиты сторон", 2), Keyword.of("заказчик", 1), Keyword.of("исполнитель", 1),
		        Keyword.of("поставщик", 1), Keyword.of("покупатель", 1)));
		KEYWORDS.put(DocumentType.INVOICE, List.of(Keyword.of("счет на оплату", 5), Keyword.of("счет-фактура", 5), Keyword.exact("счет", 2),
		    Keyword.of("к оплате", 2), Keyword.of("банк получателя", 2), Keyword.exact("бик", 1), Keyword.of("итого", 1), Keyword.exact("ндс", 1)));
		KEYWORDS.put(DocumentType.ACT,
		    List.of(Keyword.of("акт выполненных работ", 5), Keyword.of("акт оказанных услуг", 5), Keyword.of("акт приема", 4), Keyword.of("акт сдачи", 4),
		        Keyword.exact("акт", 3), Keyword.of("претензий не имеет", 3), Keyword.of("работы выполнены", 2), Keyword.of("услуги оказаны", 2)));
		KEYWORDS.put(DocumentType.WAYBILL, List.of(Keyword.of("товарная накладная", 5), Keyword.of("транспортная накладная", 5), Keyword.exact("накладная", 3),
		    Keyword.of("торг-12", 3), Keyword.of("грузоотправитель", 3), Keyword.of("грузополучатель", 3)));
	}

	@Override
	public Classification classify(String text, List<ExtractedField> fields) {
		if (text == null || text.isBlank())
			return unknown();

		String normalized = text.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("\\s+", " ");
		String title = normalized.substring(0, Math.min(TITLE_CHARS, normalized.length()));

		DocumentType best = DocumentType.UNKNOWN;
		int top = 0;
		int second = 0;
		int total = 0;
		for (Map.Entry<DocumentType, List<Keyword>> entry : KEYWORDS.entrySet()) {
			int score = entry.getValue().stream().mapToInt(k -> score(k, normalized, title)).sum();
			total += score;
			if (score > top) {
				second = top;
				top = score;
				best = entry.getKey();
			} else if (score > second) {
				second = score;
			}
		}
		if (top < MIN_SCORE || top == second)
			return unknown();
		return new Classification(best, (double) top / total);
	}

	private static int score(Keyword keyword, String text, String title) {
		Matcher matcher = keyword.pattern().matcher(text);
		int count = 0;
		while (count < MAX_COUNT && matcher.find())
			count++;
		int score = count * keyword.weight();
		if (keyword.pattern().matcher(title).find())
			score += 2 * keyword.weight();
		return score;
	}

	private static Classification unknown() {
		return new Classification(DocumentType.UNKNOWN, 0);
	}
}
