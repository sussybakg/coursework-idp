package org.coursework.processing.ocr.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.coursework.processing.ocr.Line;
import org.junit.jupiter.api.Test;
import org.opencv.core.Point;

class LineAssemblerTest {
	private static Line line(double x1, double y1, double x2, double y2, String text) {
		return new Line(new Point[]{new Point(x1, y1), new Point(x2, y1), new Point(x2, y2), new Point(x1, y2)}, text, 0.9f);
	}

	@Test
	void joinsLinesOfOneParagraph() {
		String text = LineAssembler
		    .assemble(List.of(line(10, 10, 400, 30, "Поставщик обязуется передать товар в собственность"), line(10, 32, 400, 52, "покупателя полностью")));
		assertEquals("Поставщик обязуется передать товар в собственность покупателя полностью\n", text);
	}

	@Test
	void joinsHyphenatedWord() {
		String text = LineAssembler
		    .assemble(List.of(line(10, 10, 400, 30, "Поставщик обязуется передать товар в собст-"), line(10, 32, 400, 52, "венность покупателя")));
		assertEquals("Поставщик обязуется передать товар в собственность покупателя\n", text);
	}

	@Test
	void sentenceEndKeepsLinesSeparate() {
		String text = LineAssembler.assemble(List.of(line(10, 10, 400, 30, "Срок действия: 1 год."), line(10, 32, 400, 52, "оплата по факту")));
		assertEquals("Срок действия: 1 год.\nоплата по факту\n", text);
	}

	@Test
	void bigGapMakesBlankLine() {
		String text = LineAssembler.assemble(List.of(line(10, 10, 400, 30, "Первый абзац."), line(10, 100, 400, 120, "Второй абзац.")));
		assertEquals("Первый абзац.\n\nВторой абзац.\n", text);
	}

	@Test
	void columnsOfOneRowAreSeparated() {
		String text = LineAssembler.assemble(List.of(line(10, 10, 150, 30, "Итого"), line(300, 10, 400, 30, "1 000,00")));
		assertTrue(text.contains("|"));
		assertTrue(text.startsWith("Итого"));
	}

	@Test
	void noLinesGiveEmptyText() {
		assertEquals("", LineAssembler.assemble(List.of()));
	}
}
