package org.coursework.exception;

public class FormatNotSetException extends ServerException {
    public FormatNotSetException(String message) {
        super(message);
    }
    public FormatNotSetException(String message, Throwable cause) {
        super(message, cause);
    }
}
