package org.coursework.processing.analysis;

import java.util.List;

public interface Summarizer {
    /**
     * Создает экстрактивную суммаризацию текста документа.
     *
     * @param text         исходный текст документа
     * @param fields       извлеченные структурированные поля (ИНН, суммы, даты, номера)
     * @param maxSentences максимальное количество предложений в суммаризации
     * @return суммаризация (конкатенация выбранных предложений)
     */
    String summarize(String text, List<ExtractedField> fields, int maxSentences);
}