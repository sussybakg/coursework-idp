package org.coursework.exception.system;

import org.coursework.exception.ServerException;

public class RepositoryException extends ServerException {
	public RepositoryException(String message) {
		super(message);
	}

	public RepositoryException(String message, Throwable cause) {
		super(message, cause);
	}
}
