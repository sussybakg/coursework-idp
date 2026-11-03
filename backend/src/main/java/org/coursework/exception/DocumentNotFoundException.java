package org.coursework.exception;

public class DocumentNotFoundException extends ServerException {
    public DocumentNotFoundException(String message) {
        super(message);
    }
    public DocumentNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
