package org.coursework.exception.report;

import org.coursework.exception.ServerException;

public class ReportException extends ServerException {
	public ReportException(String message) {
		super(message);
	}

	public ReportException(String message, Throwable cause) {
		super(message, cause);
	}
}
