package org.coursework.model.dto.document;

import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;

public record DocumentStatusDTO(DocumentStatus status, TextSource textSource, boolean ocrReady) {
	public DocumentStatusDTO(DocumentStatus status, TextSource textSource) {
		this(status, textSource, status == DocumentStatus.PROCESSED && textSource == TextSource.OCR);
	}
}
