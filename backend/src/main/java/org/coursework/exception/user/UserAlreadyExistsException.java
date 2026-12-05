package org.coursework.exception.user;

import org.coursework.exception.ServerException;

public class UserAlreadyExistsException extends ServerException {
	public UserAlreadyExistsException(String message) {
		super(message);
	}

	public UserAlreadyExistsException(String message, Throwable cause) {
		super(message, cause);
	}
}
