package org.coursework.exception;

public class ExtractorException extends ServerException {
    public ExtractorException(String message) {
        super(message);
    }
    public ExtractorException(String message, Throwable cause) {
        super(message, cause);
    }
}
