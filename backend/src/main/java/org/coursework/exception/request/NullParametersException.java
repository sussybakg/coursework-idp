package org.coursework.exception.request;

import org.coursework.exception.ServerException;

public class NullParametersException extends ServerException {
	public NullParametersException(String message) {
		super(message);
	}

	public NullParametersException(String message, Throwable cause) {
		super(message, cause);
	}
}
