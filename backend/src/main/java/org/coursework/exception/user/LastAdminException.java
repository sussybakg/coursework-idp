package org.coursework.exception.user;

import org.coursework.exception.ServerException;

public class LastAdminException extends ServerException {
	public LastAdminException(String message) {
		super(message);
	}

	public LastAdminException(String message, Throwable cause) {
		super(message, cause);
	}
}
