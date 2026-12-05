package org.coursework.exception.user;

import org.coursework.exception.ServerException;

public class UserNotFoundException extends ServerException {
	public UserNotFoundException(String message) {
		super(message);
	}

	public UserNotFoundException(String message, Throwable cause) {
		super(message, cause);
	}
}
