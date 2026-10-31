package org.coursework.exception;

public class NotAuthorizedException extends ServerException {
    public NotAuthorizedException(String message) {
        super(message);
    }
    public NotAuthorizedException(String message, Throwable cause) {
        super(message, cause);
    }
}
