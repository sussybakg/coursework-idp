package org.coursework.exception;

public class SelfDeleteException extends ServerException {
    public SelfDeleteException(String message) {
        super(message);
    }
    public SelfDeleteException(String message, Throwable cause) {
        super(message, cause);
    }
}
