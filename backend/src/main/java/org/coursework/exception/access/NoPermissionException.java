package org.coursework.exception.access;

import org.coursework.exception.ServerException;

public class NoPermissionException extends ServerException {
	public NoPermissionException(String message) {
		super(message);
	}

	public NoPermissionException(String message, Throwable cause) {
		super(message, cause);
	}
}
