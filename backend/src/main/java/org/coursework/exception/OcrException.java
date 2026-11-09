package org.coursework.exception;

public class OcrException extends ServerException {
    public OcrException(String message) {
        super(message);
    }
    public OcrException(String message, Throwable cause) {
        super(message, cause);
    }
}
