package org.coursework.exception.document;

import org.coursework.exception.ServerException;

public class OcrException extends ServerException {
	public OcrException(String message) {
		super(message);
	}

	public OcrException(String message, Throwable cause) {
		super(message, cause);
	}
}
