package org.coursework.exception.access;

import org.coursework.exception.ServerException;

public class UserAlreadyLoggedInException extends ServerException {
	public UserAlreadyLoggedInException(String message) {
		super(message);
	}

	public UserAlreadyLoggedInException(String message, Throwable cause) {
		super(message, cause);
	}
}
