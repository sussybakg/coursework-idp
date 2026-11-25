package org.coursework.exception;

public class ReportException extends ServerException {
	public ReportException(String message) {
		super(message);
	}

	public ReportException(String message, Throwable cause) {
		super(message, cause);
	}
}
