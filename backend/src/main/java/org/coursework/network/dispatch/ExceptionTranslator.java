package org.coursework.network.dispatch;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ServerException;
import org.coursework.network.protocol.Request;

@Log4j2
public class ExceptionTranslator {
	public DispatchResult translate(Request request, ServerException e) {
		if (e.getCause() == null) {
			log.warn("{}: {}", request.operation(), e.getMessage());
		} else {
			log.error("{}: {}", request.operation(), e.getMessage(), e);
		}
		return DispatchResult.failure(request, e.getMessage());
	}

	public DispatchResult translate(Request request, String message) {
		log.warn("{}: {}", request.operation(), message);
		return DispatchResult.failure(request, message);
	}

	public DispatchResult translate(Request request, String message, Exception e) {
		log.error("{}: {}", request.operation(), message, e);
		return DispatchResult.failure(request, message);
	}
}
