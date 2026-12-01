package org.coursework.exception.access;

import org.coursework.exception.ServerException;

public class UserNotLoggedInException extends ServerException {
	public UserNotLoggedInException(String message) {
		super(message);
	}

	public UserNotLoggedInException(String message, Throwable cause) {
		super(message, cause);
	}
}
