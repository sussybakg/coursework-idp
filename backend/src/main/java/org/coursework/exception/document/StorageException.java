package org.coursework.exception.document;

import org.coursework.exception.ServerException;

public class StorageException extends ServerException {
	public StorageException(String message) {
		super(message);
	}

	public StorageException(String message, Throwable cause) {
		super(message, cause);
	}
}
