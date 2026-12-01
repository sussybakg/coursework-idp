package org.coursework.exception.document;

import org.coursework.exception.ServerException;

public class DocumentAlreadyExistsException extends ServerException {
	public DocumentAlreadyExistsException(String message) {
		super(message);
	}

	public DocumentAlreadyExistsException(String message, Throwable cause) {
		super(message, cause);
	}
}
