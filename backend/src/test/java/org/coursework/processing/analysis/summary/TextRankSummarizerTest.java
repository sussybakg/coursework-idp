package org.coursework.processing.analysis.summary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.coursework.processing.analysis.fields.ExtractedField;
import org.coursework.processing.analysis.fields.FieldType;
import org.junit.jupiter.api.Test;

class TextRankSummarizerTest {
	private final TextRankSummarizer summarizer = new TextRankSummarizer();

	private static final String ACT_TEXT = "Исполнитель оказал услуги по настройке оборудования в полном объеме. "
	    + "Стоимость работ составила двенадцать тысяч пятьсот рублей без налога. " + "Услуги выполнены на территории заказчика в установленный срок. "
	    + "Стороны подписали настоящий акт в двух экземплярах. " + "Гарантийный срок на выполненные работы составляет двенадцать месяцев. "
	    + "Все споры решаются путем переговоров между сторонами договора.";

	@Test
	void emptyInputGivesEmptySummary() {
		assertEquals("", summarizer.summarize("", List.of(), 5));
		assertEquals("", summarizer.summarize(null, List.of(), 5));
		assertEquals("", summarizer.summarize(ACT_TEXT, List.of(), 0));
	}

	@Test
	void summaryHasNoMoreSentencesThanRequested() {
		String summary = summarizer.summarize(ACT_TEXT, List.of(), 3);
		assertFalse(summary.isBlank());
		assertTrue(summary.split("(?<=\\.)\\s+").length <= 3);
	}

	@Test
	void summarySentencesAreTakenFromTheDocumentInOriginalOrder() {
		String summary = summarizer.summarize(ACT_TEXT, List.of(), 4);
		int previous = -1;
		for (String sentence : summary.split("(?<=\\.)\\s+")) {
			int position = ACT_TEXT.indexOf(sentence);
			assertTrue(position >= 0, "Предложение не из документа: " + sentence);
			assertTrue(position > previous);
			previous = position;
		}
	}

	@Test
	void codeAndCaptionsAreNotIncluded() {
		String text = ACT_TEXT + " @media only screen and (min-device-width: 768px) { body { width: 495px; } } "
		    + "\nРисунок 6 – Сравнение вывода исходной и текущей версий.";
		String summary = summarizer.summarize(text, List.of(), 10);
		assertFalse(summary.contains("@media"));
		assertFalse(summary.contains("Рисунок"));
	}

	@Test
	void duplicateSentencesAreNotRepeated() {
		String sentence = "Исполнитель оказал услуги по настройке оборудования в полном объеме. ";
		String summary = summarizer.summarize(sentence.repeat(5) + "Стороны подписали настоящий акт в двух экземплярах.", List.of(), 5);
		assertEquals(1, summary.split("Исполнитель оказал").length - 1);
	}

	@Test
	void fallbackUsesTitleAndFieldsWhenThereAreNoSentences() {
		String text = "ТОВАРНАЯ НАКЛАДНАЯ\n| 1 | 2 | 3\nИНН 7707083893";
		String summary = summarizer.summarize(text, List.of(new ExtractedField(FieldType.INN, "7707083893")), 3);
		assertTrue(summary.startsWith("ТОВАРНАЯ НАКЛАДНАЯ."));
		assertTrue(summary.contains("7707083893"));
	}
}
