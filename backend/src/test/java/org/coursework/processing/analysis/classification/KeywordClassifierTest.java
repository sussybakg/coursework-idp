package org.coursework.processing.analysis.classification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.coursework.model.enums.document.DocumentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KeywordClassifierTest {
	private KeywordClassifier classifier;

	@BeforeEach
	void setUp() {
		classifier = new KeywordClassifier();
	}

	private DocumentType typeOf(String text) {
		return classifier.classify(text, List.of()).type();
	}

	@Test
	@DisplayName("Счёт на оплату определяется по заголовку и реквизитам")
	void invoice() {
		assertEquals(DocumentType.INVOICE, typeOf("СЧЕТ НА ОПЛАТУ № 5\nК оплате: 1000 руб. НДС 20%. Банк получателя БИК 044525225"));
	}

	@Test
	@DisplayName("Договор определяется по предмету и сторонам")
	void contract() {
		assertEquals(DocumentType.CONTRACT, typeOf("ДОГОВОР ПОСТАВКИ\nПредмет договора. Стороны: Поставщик и Покупатель. Срок действия 1 год."));
	}

	@Test
	@DisplayName("Акт оказанных услуг")
	void act() {
		assertEquals(DocumentType.ACT, typeOf("Акт оказанных услуг. Заказчик претензий не имеет."));
	}

	@Test
	@DisplayName("Товарная накладная")
	void waybill() {
		assertEquals(DocumentType.WAYBILL, typeOf("ТОВАРНАЯ НАКЛАДНАЯ (форма ТОРГ-12). Грузоотправитель и грузополучатель указаны ниже."));
	}

	@Test
	@DisplayName("Текст без признаков остаётся неопознанным")
	void unknown() {
		Classification result = classifier.classify("Сегодня хорошая погода, мы пошли гулять в парк.", List.of());
		assertEquals(DocumentType.UNKNOWN, result.type());
		assertEquals(0.0, result.confidence());
	}

	@Test
	@DisplayName("Пустой и null-текст не вызывают ошибок")
	void emptyAndNull() {
		assertEquals(DocumentType.UNKNOWN, typeOf(""));
		assertEquals(DocumentType.UNKNOWN, typeOf("   "));
		assertEquals(DocumentType.UNKNOWN, typeOf(null));
	}

	@Test
	@DisplayName("Слово «актив» не считается актом")
	void exactWordsOnly() {
		assertEquals(DocumentType.UNKNOWN, typeOf("Актив компании вырос за год."));
	}

	@Test
	@DisplayName("Уверенность лежит в пределах от 0 до 1")
	void confidenceRange() {
		double confidence = classifier.classify("СЧЕТ НА ОПЛАТУ. Договор поставки.", List.of()).confidence();
		assertTrue(confidence >= 0 && confidence <= 1);
	}
}
