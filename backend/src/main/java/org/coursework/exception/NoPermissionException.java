package org.coursework.exception;

public class NoPermissionException extends ServerException {
    public NoPermissionException(String message) {
        super(message);
    }
    public NoPermissionException(String message, Throwable cause) {
        super(message, cause);
    }
}
