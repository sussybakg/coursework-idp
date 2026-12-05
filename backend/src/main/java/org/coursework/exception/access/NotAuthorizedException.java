package org.coursework.exception.access;

import org.coursework.exception.ServerException;

public class NotAuthorizedException extends ServerException {
	public NotAuthorizedException(String message) {
		super(message);
	}

	public NotAuthorizedException(String message, Throwable cause) {
		super(message, cause);
	}
}
