package org.coursework.exception.request;

import org.coursework.exception.ServerException;

public class BadRequestException extends ServerException {
	public BadRequestException(String message, Throwable cause) {
		super(message, cause);
	}

	public BadRequestException(String message) {
		super(message);
	}
}
