package org.coursework.exception.document;

import org.coursework.exception.ServerException;

public class ExtractorException extends ServerException {
	public ExtractorException(String message) {
		super(message);
	}

	public ExtractorException(String message, Throwable cause) {
		super(message, cause);
	}
}
