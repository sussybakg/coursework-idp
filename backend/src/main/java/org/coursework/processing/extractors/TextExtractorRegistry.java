package org.coursework.processing.extractors;

import java.nio.charset.Charset;
import java.util.EnumMap;
import java.util.Map;
import lombok.NonNull;
import org.coursework.exception.ServerException;
import org.coursework.model.enums.document.DocumentFormat;

public class TextExtractorRegistry {
	private final Map<DocumentFormat, TextExtractor> extractors = new EnumMap<>(DocumentFormat.class);

	public TextExtractorRegistry(@NonNull Charset textCharset) {
		extractors.put(DocumentFormat.DOCX, new DocxExtractor());
		extractors.put(DocumentFormat.PDF, new PdfExtractor());
		extractors.put(DocumentFormat.TXT, new TxtExtractor(textCharset));
	}

	public TextExtractor forFormat(DocumentFormat format) {
		if (format == null) {
			throw new ServerException("Не указан формат документа");
		}
		TextExtractor extractor = extractors.get(format);
		if (extractor == null) {
			throw new ServerException("Для формата " + format + " нет извлекателя текста");
		}
		return extractor;
	}
}
