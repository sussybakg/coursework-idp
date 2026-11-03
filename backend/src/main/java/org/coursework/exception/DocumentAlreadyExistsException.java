package org.coursework.exception;

public class DocumentAlreadyExistsException extends ServerException {
    public DocumentAlreadyExistsException(String message) {
        super(message);
    }
    public DocumentAlreadyExistsException(String message, Throwable cause) {
        super(message, cause);
    }
}
