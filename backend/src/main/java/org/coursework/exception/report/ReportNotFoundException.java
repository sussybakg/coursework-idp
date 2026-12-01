package org.coursework.exception.report;

import org.coursework.exception.ServerException;

public class ReportNotFoundException extends ServerException {
	public ReportNotFoundException(String message) {
		super(message);
	}
}
