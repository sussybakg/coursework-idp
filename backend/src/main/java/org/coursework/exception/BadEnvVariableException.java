package org.coursework.exception;

public class BadEnvVariableException extends ServerException {
    public BadEnvVariableException(String message) {
        super(message);
    }
    public BadEnvVariableException(String message, Throwable cause) {
        super(message, cause);
    }
}
