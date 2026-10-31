package org.coursework.exception;

public class UserNotLoggedInException extends ServerException {
    public UserNotLoggedInException(String message) {
        super(message);
    }
    public UserNotLoggedInException(String message, Throwable cause) {
        super(message, cause);
    }
}
