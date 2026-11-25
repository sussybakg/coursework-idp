package org.coursework.network.dispatch;

import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;

public record DispatchResult(Response response, SessionChange sessionChange) {

	public static DispatchResult success(Request request, String message, String data) {
		return withChange(request, message, data, new SessionChange.None());
	}

	public static DispatchResult withPayload(Request request, String message, String data, byte[] payload) {
		return new DispatchResult(new Response(request.getId(), true, message, data, payload), new SessionChange.None());
	}

	public static DispatchResult withChange(Request request, String message, String data, SessionChange change) {
		return new DispatchResult(new Response(request.getId(), true, message, data), change);
	}

	public static DispatchResult failure(Request request, String message) {
		return new DispatchResult(new Response(request.getId(), false, message, null), new SessionChange.None());
	}
}
