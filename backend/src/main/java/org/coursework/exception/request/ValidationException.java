package org.coursework.exception.request;

import org.coursework.exception.ServerException;

public class ValidationException extends ServerException {
	public ValidationException(String message) {
		super(message);
	}

	public ValidationException(String message, Throwable cause) {
		super(message, cause);
	}
}
