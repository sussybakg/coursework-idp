package org.coursework.exception.document;

import org.coursework.exception.ServerException;

public class DocumentNotFoundException extends ServerException {
	public DocumentNotFoundException(String message) {
		super(message);
	}

	public DocumentNotFoundException(String message, Throwable cause) {
		super(message, cause);
	}
}
