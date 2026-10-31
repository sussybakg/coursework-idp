package org.coursework.network.dispatch;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;

@Log4j2
public class ExceptionTranslator {
    public DispatchResult translate(Request request, Exception e) {
        log.error(e.getMessage(), e);
        return failure(request, e.getMessage());
    }
    public DispatchResult translate(Request request, String message) {
        log.error(message);
        return failure(request, message);
    }
    public DispatchResult translate(Request request, String message, Exception e) {
        log.error(message, e);
        return failure(request, message);
    }
    private DispatchResult failure(Request request, String message) {
        return new DispatchResult(new Response(
                request.getId(),
                false,
                message,
                null),
                new SessionChange.None());
    }
}
