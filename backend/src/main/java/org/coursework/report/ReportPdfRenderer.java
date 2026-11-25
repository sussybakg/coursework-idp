package org.coursework.report;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.coursework.exception.ReportException;
import org.coursework.model.dto.report.ReportData;

public class ReportPdfRenderer {
	private static final PDRectangle PAGE = PDRectangle.A4;
	private static final float MARGIN = 50f;
	private static final float FOOTER_SPACE = 24f;
	private static final float TITLE_SIZE = 18f;
	private static final float HEADING_SIZE = 12.5f;
	private static final float BODY_SIZE = 10f;
	private static final float TEXT_SIZE = 9f;
	private static final float LEADING = 1.35f;
	private static final float NAME_COLUMN = 130f;

	private final byte[] regularFont;
	private final byte[] boldFont;

	public ReportPdfRenderer() {
		this.regularFont = loadResource("/fonts/DejaVuSans.ttf");
		this.boldFont = loadResource("/fonts/DejaVuSans-Bold.ttf");
	}

	public byte[] render(ReportData data) {
		try (PDDocument doc = new PDDocument()) {
			PDFont regular = PDType0Font.load(doc, new ByteArrayInputStream(regularFont));
			PDFont bold = PDType0Font.load(doc, new ByteArrayInputStream(boldFont));
			PDDocumentInformation info = new PDDocumentInformation();
			info.setTitle(data.title());
			doc.setDocumentInformation(info);

			Canvas canvas = new Canvas(doc, regular, bold);
			draw(canvas, data);
			canvas.finish();

			ByteArrayOutputStream out = new ByteArrayOutputStream();
			doc.save(out);
			return out.toByteArray();
		} catch (IOException e) {
			throw new ReportException("Не удалось сформировать PDF-отчёт", e);
		}
	}

	private static void draw(Canvas c, ReportData d) throws IOException {
		c.line(d.title(), c.bold, TITLE_SIZE, MARGIN);
		c.gap(4);
		c.line("Сформирован: " + d.generatedAt() + "   Автор: " + d.author(), c.regular, BODY_SIZE, MARGIN);

		c.heading("Сведения о документе");
		for (ReportData.Property p : d.properties()) {
			c.property(p.name(), p.value());
		}
		c.property("Тип документа", d.classification());

		c.heading("Краткое содержание");
		c.paragraph(blankToDash(d.summary()), c.regular, BODY_SIZE);

		c.heading("Извлечённые поля");
		if (d.fields().isEmpty()) {
			c.paragraph("Поля не найдены", c.regular, BODY_SIZE);
		} else {
			c.fieldsTable(d.fields());
		}

		c.heading("Текст документа (источник: " + d.textSource() + ")");
		if (d.text().isBlank()) {
			c.paragraph("Текст не найден. Если это скан, создайте отчёт с включённым OCR", c.regular, BODY_SIZE);
		} else {
			c.text(d.text());
		}
		if (d.textTruncated()) {
			c.gap(4);
			c.paragraph("Текст слишком длинный и показан не полностью", c.bold, BODY_SIZE);
		}
	}

	private static String blankToDash(String s) {
		return s == null || s.isBlank() ? "—" : s;
	}

	private static byte[] loadResource(String path) {
		try (InputStream in = ReportPdfRenderer.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new ReportException("Не найден шрифт для отчётов: " + path);
			}
			return in.readAllBytes();
		} catch (IOException e) {
			throw new ReportException("Не удалось прочитать шрифт " + path, e);
		}
	}

	/** Текущая страница, курсор и примитивы рисования. Новая страница создаётся, когда не хватает места. */
	private static final class Canvas {
		private final PDDocument doc;
		final PDFont regular;
		final PDFont bold;
		private final List<PDPage> pages = new ArrayList<>();
		private final Map<PDFont, Map<Integer, Boolean>> glyphs = new HashMap<>();
		private PDPageContentStream stream;
		private float y;

		Canvas(PDDocument doc, PDFont regular, PDFont bold) throws IOException {
			this.doc = doc;
			this.regular = regular;
			this.bold = bold;
			newPage();
		}

		private float contentWidth() {
			return PAGE.getWidth() - 2 * MARGIN;
		}

		private void newPage() throws IOException {
			if (stream != null) {
				stream.close();
			}
			PDPage page = new PDPage(PAGE);
			doc.addPage(page);
			pages.add(page);
			stream = new PDPageContentStream(doc, page);
			y = PAGE.getHeight() - MARGIN;
		}

		private void ensure(float height) throws IOException {
			if (y - height < MARGIN + FOOTER_SPACE) {
				newPage();
			}
		}

		void gap(float height) {
			y -= height;
		}

		/** Одна строка текста, уже помещающаяся в ширину. */
		void line(String text, PDFont font, float size, float x) throws IOException {
			float height = size * LEADING;
			ensure(height);
			y -= height;
			show(clean(text, font), font, size, x, y);
		}

		void heading(String text) throws IOException {
			gap(12);
			ensure(HEADING_SIZE * LEADING * 3);          // заголовок не остаётся один в конце страницы
			line(text, bold, HEADING_SIZE, MARGIN);
			stream.setStrokingColor(0.75f);
			stream.setLineWidth(0.5f);
			stream.moveTo(MARGIN, y - 3);
			stream.lineTo(PAGE.getWidth() - MARGIN, y - 3);
			stream.stroke();
			gap(5);
		}

		void paragraph(String text, PDFont font, float size) throws IOException {
			for (String l : TextWrapper.wrap(clean(text, font), contentWidth(), s -> width(s, font, size))) {
				line(l, font, size, MARGIN);
			}
		}

		void property(String name, String value) throws IOException {
			List<String> lines = TextWrapper.wrap(clean(blankToDash(value), regular), contentWidth() - NAME_COLUMN, s -> width(s, regular, BODY_SIZE));
			float height = BODY_SIZE * LEADING;
			ensure(height);
			show(clean(name, bold), bold, BODY_SIZE, MARGIN, y - height);
			for (String l : lines) {
				line(l, regular, BODY_SIZE, MARGIN + NAME_COLUMN);
			}
		}

		/** Таблица «Тип | Значение | Графа» с повтором шапки на новой странице. */
		void fieldsTable(List<ReportData.FieldRow> rows) throws IOException {
			float total = contentWidth();
			float[] w = {110f, total * 0.40f, total - 110f - total * 0.40f};
			float[] x = {MARGIN, MARGIN + w[0], MARGIN + w[0] + w[1]};
			tableRow(new String[]{"Тип", "Значение", "Графа"}, w, x, bold);
			for (ReportData.FieldRow r : rows) {
				tableRow(new String[]{r.type(), r.value(), r.label()}, w, x, regular);
			}
		}

		private void tableRow(String[] cells, float[] w, float[] x, PDFont font) throws IOException {
			List<List<String>> wrapped = new ArrayList<>();
			int maxLines = 1;
			for (int i = 0; i < cells.length; i++) {
				List<String> lines = TextWrapper.wrap(clean(cells[i] == null ? "" : cells[i], font), w[i] - 8, s -> width(s, font, BODY_SIZE));
				wrapped.add(lines);
				maxLines = Math.max(maxLines, lines.size());
			}
			float rowHeight = maxLines * BODY_SIZE * LEADING + 4;
			ensure(rowHeight);
			float top = y;
			for (int i = 0; i < cells.length; i++) {
				float cy = top;
				for (String l : wrapped.get(i)) {
					cy -= BODY_SIZE * LEADING;
					show(l, font, BODY_SIZE, x[i], cy);
				}
			}
			y = top - rowHeight;
			stream.setStrokingColor(0.85f);
			stream.setLineWidth(0.4f);
			stream.moveTo(MARGIN, y + 1);
			stream.lineTo(PAGE.getWidth() - MARGIN, y + 1);
			stream.stroke();
		}

		/** Полный текст документа: строки как в источнике, подряд идущие пустые строки схлопываются. */
		void text(String text) throws IOException {
			boolean previousBlank = false;
			for (String raw : text.split("\n", -1)) {
				String paragraph = clean(raw, regular);
				if (paragraph.isBlank()) {
					if (!previousBlank) {
						gap(TEXT_SIZE * 0.6f);
					}
					previousBlank = true;
					continue;
				}
				previousBlank = false;
				for (String l : TextWrapper.wrap(paragraph, contentWidth(), s -> width(s, regular, TEXT_SIZE))) {
					line(l, regular, TEXT_SIZE, MARGIN);
				}
			}
		}

		/** Номера страниц рисуются в конце, когда их общее число уже известно. */
		void finish() throws IOException {
			stream.close();
			stream = null;
			int n = pages.size();
			for (int i = 0; i < n; i++) {
				try (PDPageContentStream footer = new PDPageContentStream(doc, pages.get(i), PDPageContentStream.AppendMode.APPEND, true, true)) {
					String label = "Стр. " + (i + 1) + " из " + n;
					float labelWidth = width(label, regular, 8f);
					footer.beginText();
					footer.setFont(regular, 8f);
					footer.newLineAtOffset(PAGE.getWidth() - MARGIN - labelWidth, MARGIN - 8);
					footer.showText(label);
					footer.endText();
				}
			}
		}

		private void show(String text, PDFont font, float size, float x, float baseline) throws IOException {
			if (text.isEmpty()) {
				return;
			}
			stream.beginText();
			stream.setFont(font, size);
			stream.newLineAtOffset(x, baseline);
			stream.showText(text);
			stream.endText();
		}

		private float width(String text, PDFont font, float size) {
			try {
				return font.getStringWidth(text) / 1000f * size;
			} catch (IOException | IllegalArgumentException e) {
				return text.length() * size;             // сюда не попадаем: текст уже очищен, но не падаем на лишней строке
			}
		}

		/** Убирает управляющие символы, а символы, которых нет в шрифте, заменяет на «?»: иначе PDFBox бросает исключение. */
		private String clean(String text, PDFont font) {
			StringBuilder sb = new StringBuilder(text.length());
			text.codePoints().forEach(cp -> {
				if (cp == '\t') {
					sb.append("    ");
				} else if (cp < 0x20 || cp == 0x7F || (cp >= 0x80 && cp < 0xA0) || cp == 0x2028 || cp == 0x2029) {
					// управляющий символ: пропускаем
				} else if (supports(font, cp)) {
					sb.appendCodePoint(cp);
				} else {
					sb.append('?');
				}
			});
			return sb.toString();
		}

		private boolean supports(PDFont font, int codePoint) {
			return glyphs.computeIfAbsent(font, f -> new HashMap<>()).computeIfAbsent(codePoint, cp -> {
				try {
					font.getStringWidth(new String(Character.toChars(cp)));
					return true;
				} catch (IOException | IllegalArgumentException e) {
					return false;
				}
			});
		}
	}
}
