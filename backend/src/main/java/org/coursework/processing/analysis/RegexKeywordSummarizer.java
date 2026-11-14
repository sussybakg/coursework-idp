package org.coursework.processing.analysis;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.coursework.model.enums.document.DocumentType;

public class RegexKeywordSummarizer implements Summarizer {

    private static final int MIN_SENTENCE_LENGTH = 15;
    private static final int MAX_SENTENCE_LENGTH = 500;
    private static final Pattern SENTENCE_SPLITTER = Pattern.compile("(?<=[.!?])\\s+(?=[А-ЯA-Z0-9\"«])");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    // Ключевые слова-индикаторы важности по типам документов
    private static final Map<DocumentType, List<WeightedKeyword>> TYPE_KEYWORDS = new EnumMap<>(DocumentType.class);

    static {
        // ДОГОВОР
        TYPE_KEYWORDS.put(DocumentType.CONTRACT, List.of(
                kw("предмет договора", 10), kw("стороны", 8), kw("ответственность сторон", 9),
                kw("срок действия", 7), kw("реквизиты сторон", 7), kw("форс-мажор", 6),
                kw("расторжение", 8), kw("штрафные санкции", 7), kw("пени", 6), kw("уставный капитал", 5),
                kw("заказчик", 6), kw("исполнитель", 6), kw("подрядчик", 6), kw("поставщик", 5), kw("покупатель", 5),
                kw("конфиденциальность", 6), kw("интеллектуальная собственность", 5), kw("разрешение споров", 7)
        ));

        // СЧЁТ / СЧЁТ-ФАКТУРА
        TYPE_KEYWORDS.put(DocumentType.INVOICE, List.of(
                kw("счет на оплату", 10), kw("счет-фактура", 10), kw("к оплате", 9),
                kw("итого", 7), kw("всего к оплате", 9), kw("ндс", 6), kw("без ндс", 5),
                kw("банк получателя", 6), kw("бик", 5), kw("корсчет", 5), kw("расчетный счет", 5),
                kw("платежное назначение", 6), kw("наименование товара", 5), kw("количество", 4),
                kw("цена за единицу", 5), kw("сумма", 6)
        ));

        // АКТ
        TYPE_KEYWORDS.put(DocumentType.ACT, List.of(
                kw("акт выполненных работ", 10), kw("акт оказанных услуг", 10), kw("акт приема-передачи", 9),
                kw("акт сдачи", 8), kw("претензий не имеет", 8), kw("работы выполнены", 7),
                kw("услуги оказаны", 7), kw("качество выполненных работ", 6), kw("подписано сторонами", 7),
                kw("дата подписания", 6), kw("представитель заказчика", 5), kw("представитель исполнителя", 5),
                kw("объем работ", 6), kw("стоимость работ", 7)
        ));

        // НАКЛАДНАЯ
        TYPE_KEYWORDS.put(DocumentType.WAYBILL, List.of(
                kw("товарная накладная", 10), kw("транспортная накладная", 10), kw("торг-12", 8),
                kw("грузоотправитель", 7), kw("грузополучатель", 7), kw("перевозчик", 6),
                kw("наименование груза", 6), kw("количество мест", 5), kw("вес брутто", 5), kw("вес нетто", 5),
                kw("места отгрузки", 5), kw("место назначения", 5), kw("дата отгрузки", 5), kw("подпись отправителя", 4)
        ));

        // ОБЩИЕ ДЕЛОВЫЕ ТЕРМИНЫ (для UNKNOWN и общих случаев)
        TYPE_KEYWORDS.put(DocumentType.UNKNOWN, List.of(
                kw("итого", 5), kw("всего", 4), kw("сумма", 5), kw("подпись", 4), kw("дата", 3),
                kw("директор", 4), kw("печать", 4), kw("м.п.", 3), kw("утверждаю", 3), kw("согласовано", 3)
        ));
    }

    // Ключевые слова для извлеченных полей (повышают вес предложений, содержащих эти поля)
    private static final Map<FieldType, Integer> FIELD_BOOST = Map.of(
            FieldType.INN, 8,
            FieldType.AMOUNT, 7,
            FieldType.DATE, 5,
            FieldType.DOC_NUMBER, 6
    );

    private static WeightedKeyword kw(String text, int weight) {
        return new WeightedKeyword(Pattern.compile("(?<!\\p{L})" + Pattern.quote(text) + "(?!\\p{L})", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE), weight);
    }

    private record WeightedKeyword(Pattern pattern, int weight) {}

    @Override
    public String summarize(String text, List<ExtractedField> fields, int maxSentences) {
        if (text == null || text.isBlank() || maxSentences <= 0) {
            return "";
        }

        // Нормализация и разбиение на предложения
        String normalized = normalize(text);
        List<String> sentences = splitSentences(normalized);
        if (sentences.isEmpty()) {
            return "";
        }

        // Определение типа документа по ключевым словам (упрощенная эвристика)
        DocumentType docType = detectType(normalized);

        // Подготовка множества значений полей для быстрого поиска
        Map<FieldType, List<String>> fieldValuesByType = new EnumMap<>(FieldType.class);
        for (ExtractedField field : fields) {
            fieldValuesByType.computeIfAbsent(field.type(), k -> new ArrayList<>()).add(field.value().toLowerCase(Locale.ROOT));
        }

        // Оценка каждого предложения
        List<ScoredSentence> scored = new ArrayList<>();
        for (int i = 0; i < sentences.size(); i++) {
            String sentence = sentences.get(i);
            if (sentence.length() < MIN_SENTENCE_LENGTH || sentence.length() > MAX_SENTENCE_LENGTH) {
                continue;
            }
            int score = scoreSentence(sentence, docType, fieldValuesByType);
            // Бонус за позицию: первые предложения чаще содержат суть
            if (i < 3) score += 3;
            else if (i < 6) score += 1;
            scored.add(new ScoredSentence(i, sentence, score));
        }

        // Сортировка по убыванию веса
        scored.sort((a, b) -> Integer.compare(b.score(), a.score()));

        // Выбор топ-N предложений, сохраняя исходный порядок
        List<ScoredSentence> selected = scored.stream()
                .limit(maxSentences)
                .sorted((a, b) -> Integer.compare(a.index(), b.index()))
                .toList();

        if (selected.isEmpty()) {
            // Фоллбек: первые предложения
            return sentences.stream().limit(maxSentences).reduce("", (a, b) -> a + (a.isEmpty() ? "" : " ") + b);
        }

        return selected.stream()
                .map(ScoredSentence::sentence)
                .reduce("", (a, b) -> a + (a.isEmpty() ? "" : " ") + b);
    }

    private String normalize(String text) {
        return WHITESPACE.matcher(text.replace('ё', 'е').replace('Ё', 'Е')).replaceAll(" ").trim();
    }

    private List<String> splitSentences(String text) {
        List<String> result = new ArrayList<>();
        Matcher m = SENTENCE_SPLITTER.matcher(text);
        int lastEnd = 0;
        while (m.find()) {
            String sentence = text.substring(lastEnd, m.start()).trim();
            if (!sentence.isEmpty()) result.add(sentence);
            lastEnd = m.end();
        }
        // Последнее предложение
        if (lastEnd < text.length()) {
            String last = text.substring(lastEnd).trim();
            if (!last.isEmpty()) result.add(last);
        }
        return result;
    }

    private DocumentType detectType(String text) {
        DocumentType best = DocumentType.UNKNOWN;
        int bestScore = 0;
        for (Map.Entry<DocumentType, List<WeightedKeyword>> entry : TYPE_KEYWORDS.entrySet()) {
            int score = 0;
            for (WeightedKeyword kw : entry.getValue()) {
                if (kw.pattern().matcher(text).find()) {
                    score += kw.weight();
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = entry.getKey();
            }
        }
        return best;
    }

    private int scoreSentence(String sentence, DocumentType docType, Map<FieldType, List<String>> fieldValues) {
        int score = 0;
        String lower = sentence.toLowerCase(Locale.ROOT);

        // 1. Ключевые слова типа документа
        for (WeightedKeyword kw : TYPE_KEYWORDS.getOrDefault(docType, TYPE_KEYWORDS.get(DocumentType.UNKNOWN))) {
            if (kw.pattern().matcher(sentence).find()) {
                score += kw.weight();
            }
        }

        // 2. Наличие значений извлеченных полей
        for (Map.Entry<FieldType, List<String>> entry : fieldValues.entrySet()) {
            int boost = FIELD_BOOST.getOrDefault(entry.getKey(), 0);
            for (String value : entry.getValue()) {
                if (lower.contains(value)) {
                    score += boost;
                    break; // один раз за тип поля
                }
            }
        }

        // 3. Паттерны денежных сумм (даже если не извлеклись как поля)
        if (Pattern.compile("\\d{1,3}(?:[ \\u00A0]\\d{3})+[.,]\\d{2}\\s*(?:руб|₽|р\\.)").matcher(sentence).find()) {
            score += 5;
        }

        // 4. Паттерны дат
        if (Pattern.compile("\\d{1,2}\\.\\d{1,2}\\.\\d{4}").matcher(sentence).find()) {
            score += 3;
        }

        // 5. Наличие структурных маркеров
        if (lower.contains("№") || lower.contains("номер")) score += 2;
        if (lower.matches(".*\\b(?:гарантирует|обязуется|подтверждает|уведомляет|требует|соглашается)\\b.*")) score += 3;

        return score;
    }

    private record ScoredSentence(int index, String sentence, int score) {}
}