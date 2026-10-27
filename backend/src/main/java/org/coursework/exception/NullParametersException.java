package org.coursework.exception;

public class NullParametersException extends ServerException {
    public NullParametersException(String message) {
        super(message);
    }
    public NullParametersException(String message, Throwable cause) {
        super(message, cause);
    }
}
