package org.coursework.document.processing.analysis;

import org.coursework.document.enums.DocumentType;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Check {
    static int fails = 0;
    static void check(boolean ok, String what) { if (!ok) fails++; System.out.println((ok ? "OK   " : "FAIL ") + what); }
    static Set<String> values(List<ExtractedField> f, FieldType t) {
        Set<String> s = new TreeSet<>(); for (ExtractedField x : f) if (x.type() == t) s.add(x.value()); return s;
    }
    public static void main(String[] a) {
        RegexFieldExtractor ex = RegexFieldExtractor.withStandardRules();
        KeywordClassifier cl = new KeywordClassifier();

        String contract = """
            ДОГОВОР ПОСТАВКИ № 15/2024
            г. Минск                                   «12» марта 2024 г.
            Общество с ограниченной ответственностью «Ромашка» (ИНН 7707083893), именуемое Поставщик,
            и ООО «Василёк» (ИНН/КПП 7736207543/770701001), именуемое Покупатель, заключили договор.
            1. Предмет договора. Поставщик обязуется поставить товар на сумму 1 250 000,50 руб.
            Срок действия договора до 31.12.2025. Ответственность сторон определяется законом.
            Реквизиты сторон: ...""";
        List<ExtractedField> f = ex.extract(contract);
        check(values(f, FieldType.DATE).equals(Set.of("2024-03-12", "2025-12-31")), "даты: словесная и числовая -> " + values(f, FieldType.DATE));
        check(values(f, FieldType.AMOUNT).equals(Set.of("1250000.50")), "сумма с пробелами и запятой -> " + values(f, FieldType.AMOUNT));
        check(values(f, FieldType.INN).equals(Set.of("7707083893", "7736207543")), "ИНН, в том числе из «ИНН/КПП» -> " + values(f, FieldType.INN));
        check(values(f, FieldType.DOC_NUMBER).equals(Set.of("15/2024")), "номер документа -> " + values(f, FieldType.DOC_NUMBER));
        Classification c = cl.classify(contract, f);
        check(c.type() == DocumentType.CONTRACT, "классификация договора -> " + c);

        String invoice = """
            Счёт на оплату № 45 от 05.04.2024
            Банк получателя: ПАО «Банк», БИК 044525225, р/с 40702810000000000001
            Наименование: консультационные услуги. Итого: 100 000 (сто тысяч) рублей, в т.ч. НДС 20% 16 666,67 руб.
            К оплате: 100 000,00 руб.""";
        f = ex.extract(invoice);
        c = cl.classify(invoice, f);
        check(c.type() == DocumentType.INVOICE, "классификация счёта -> " + c);
        check(values(f, FieldType.AMOUNT).containsAll(Set.of("100000.00", "16666.67")), "суммы со скобками -> " + values(f, FieldType.AMOUNT));

        String act = """
            АКТ выполненных работ № 7 от 30 апреля 2024 года
            Исполнитель выполнил работы в полном объёме. Работы выполнены, Заказчик претензий не имеет.
            Стоимость работ 75 000 руб.""";
        c = cl.classify(act, ex.extract(act));
        check(c.type() == DocumentType.ACT, "классификация акта -> " + c);

        String waybill = """
            Товарная накладная (ТОРГ-12) № 123
            Грузоотправитель: ООО «Ромашка». Грузополучатель: ООО «Василёк». Итого 20 000 руб.""";
        c = cl.classify(waybill, ex.extract(waybill));
        check(c.type() == DocumentType.WAYBILL, "классификация накладной -> " + c);

        c = cl.classify("Здравствуйте! Фактически практика показала, что актуальные контакты изменились.", List.of());
        check(c.type() == DocumentType.UNKNOWN, "«актуальн», «фактически» не принимаются за слово «акт» -> " + c);
        check(cl.classify("", List.of()).type() == DocumentType.UNKNOWN, "пустой текст -> UNKNOWN");
        check(cl.classify("договор акт накладная счет", List.of()).type() == DocumentType.UNKNOWN, "ничья/слабые признаки -> UNKNOWN");

        // отсев мусора
        f = ex.extract("Дата 31.02.2024, 12.13.2024, 01.01.0001. ИНН 7707083894. Сумма 5 000 штук.");
        check(f.isEmpty(), "несуществующие даты, ИНН с неверной суммой, «штук» вместо «руб» не извлекаются -> " + f);
        f = ex.extract("ИНН 500100732259");
        check(values(f, FieldType.INN).equals(Set.of("500100732259")), "12-значный ИНН физлица -> " + values(f, FieldType.INN));
        f = ex.extract("Оплата 5000 ₽ и 2 500,5 р. и 10 руб.");
        check(values(f, FieldType.AMOUNT).equals(new TreeSet<>(Set.of("5000.00", "2500.50", "10.00"))), "₽, «р.», дробная часть из одной цифры -> " + values(f, FieldType.AMOUNT));
        check(ex.extract(null).isEmpty() && ex.extract("  ").isEmpty(), "null и пустая строка");
        System.out.println(fails == 0 ? "ВСЕ ПРОВЕРКИ ПРОЙДЕНЫ" : "ПРОВАЛОВ: " + fails);
    }
}

