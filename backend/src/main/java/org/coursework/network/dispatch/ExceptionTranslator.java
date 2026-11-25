package org.coursework.network.dispatch;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ServerException;
import org.coursework.network.protocol.Request;

@Log4j2
public class ExceptionTranslator {

	public DispatchResult translate(Request request, ServerException e) {
		if (e.getCause() == null) {
			log.warn("{}: {}", request.getOperation(), e.getMessage());
		} else {
			log.error("{}: {}", request.getOperation(), e.getMessage(), e);
		}
		return DispatchResult.failure(request, e.getMessage());
	}

	public DispatchResult translate(Request request, String message) {
		log.warn("{}: {}", request.getOperation(), message);
		return DispatchResult.failure(request, message);
	}

	public DispatchResult translate(Request request, String message, Exception e) {
		log.error("{}: {}", request.getOperation(), message, e);
		return DispatchResult.failure(request, message);
	}
}
