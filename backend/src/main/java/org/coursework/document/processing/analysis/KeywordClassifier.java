package org.coursework.document.processing.analysis;

import org.coursework.document.enums.DocumentType;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class KeywordClassifier implements Classifier {
    private static final int TITLE_CHARS = 300;
    private static final int MAX_COUNT_PER_KEYWORD = 3;
    private static final int MIN_SCORE = 4;

    record Keyword(Pattern pattern, int weight) {
        static Keyword phrase(String text, int weight) {
            return new Keyword(Pattern.compile("(?<!\\p{L})" + Pattern.quote(text)), weight);
        }
        static Keyword word(String text, int weight) {
            return new Keyword(Pattern.compile("(?<!\\p{L})" + Pattern.quote(text) + "(?!\\p{L})"), weight);
        }
    }

    private final Map<DocumentType, List<Keyword>> keywords;
    private final Map<DocumentType, Map<FieldType, Integer>> fieldWeights;

    public KeywordClassifier() {
        keywords = new EnumMap<>(DocumentType.class);
        keywords.put(DocumentType.CONTRACT, List.of(
                Keyword.phrase("договор", 3), Keyword.phrase("предмет договор", 3), Keyword.phrase("стороны", 1),
                Keyword.phrase("ответственность сторон", 2), Keyword.phrase("срок действия", 2),
                Keyword.phrase("реквизиты сторон", 2), Keyword.phrase("заказчик", 1), Keyword.phrase("исполнитель", 1),
                Keyword.phrase("поставщик", 1), Keyword.phrase("покупатель", 1)));
        keywords.put(DocumentType.INVOICE, List.of(
                Keyword.phrase("счет на оплату", 5), Keyword.phrase("счет-фактура", 5), Keyword.word("счет", 2),
                Keyword.phrase("к оплате", 2), Keyword.phrase("банк получателя", 2), Keyword.word("бик", 1),
                Keyword.phrase("итого", 1), Keyword.word("ндс", 1)));
        keywords.put(DocumentType.ACT, List.of(
                Keyword.phrase("акт выполненных работ", 5), Keyword.phrase("акт оказанных услуг", 5),
                Keyword.phrase("акт приема", 4), Keyword.phrase("акт сдачи", 4), Keyword.word("акт", 3),
                Keyword.phrase("претензий не имеет", 3), Keyword.phrase("работы выполнены", 2),
                Keyword.phrase("услуги оказаны", 2)));
        keywords.put(DocumentType.WAYBILL, List.of(
                Keyword.phrase("товарная накладная", 5), Keyword.phrase("транспортная накладная", 5),
                Keyword.word("накладная", 3), Keyword.phrase("торг-12", 3), Keyword.phrase("грузоотправитель", 3),
                Keyword.phrase("грузополучатель", 3)));

        fieldWeights = new EnumMap<>(DocumentType.class);
        fieldWeights.put(DocumentType.INVOICE, Map.of(FieldType.AMOUNT, 1));
        fieldWeights.put(DocumentType.ACT, Map.of(FieldType.AMOUNT, 1));
        fieldWeights.put(DocumentType.WAYBILL, Map.of(FieldType.AMOUNT, 1));
    }

    @Override
    public Classification classify(String text, List<ExtractedField> fields) {
        if (text == null || text.isBlank()) return new Classification(DocumentType.UNKNOWN, 0);

        String normalized = normalize(text);
        String title = normalized.substring(0, Math.min(TITLE_CHARS, normalized.length()));

        Map<DocumentType, Integer> scores = new EnumMap<>(DocumentType.class);
        keywords.forEach((type, list) -> {
            int score = 0;
            for (Keyword k : list) score += keywordScore(k, normalized, title);
            for (ExtractedField f : fields) score += fieldWeights.getOrDefault(type, Map.of()).getOrDefault(f.type(), 0);
            scores.put(type, score);
        });

        DocumentType best = DocumentType.UNKNOWN;
        int top = 0, second = 0, total = 0;
        for (Map.Entry<DocumentType, Integer> e : scores.entrySet()) {
            total += e.getValue();
            if (e.getValue() > top) { second = top; top = e.getValue(); best = e.getKey(); }
            else if (e.getValue() > second) { second = e.getValue(); }
        }
        if (top < MIN_SCORE || top == second) return new Classification(DocumentType.UNKNOWN, 0);
        return new Classification(best, (double) top / total);
    }

    private static int keywordScore(Keyword k, String text, String title) {
        int count = 0;
        Matcher m = k.pattern().matcher(text);
        while (m.find() && count < MAX_COUNT_PER_KEYWORD) count++;
        int score = count * k.weight();
        if (k.pattern().matcher(title).find()) score += k.weight() * 2;
        return score;
    }

    static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("\\s+", " ");
    }
}
