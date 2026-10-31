package org.coursework.exception;

public class UserAlreadyLoggedInException extends ServerException {
    public UserAlreadyLoggedInException(String message) {
        super(message);
    }
    public UserAlreadyLoggedInException(String message, Throwable cause) {
        super(message, cause);
    }
}
