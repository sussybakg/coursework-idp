package org.coursework.exception.user;

import org.coursework.exception.ServerException;

public class SelfDeleteException extends ServerException {
	public SelfDeleteException(String message) {
		super(message);
	}

	public SelfDeleteException(String message, Throwable cause) {
		super(message, cause);
	}
}
