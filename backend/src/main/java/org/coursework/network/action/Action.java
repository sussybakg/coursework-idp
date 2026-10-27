package org.coursework.network.action;

import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;

public interface Action {
    DispatchResult execute(Request request, RequestContext context);

    default DispatchResult failure(Request request, String message) {
        return new DispatchResult(
                new Response(request.getId(), false, message, null),
                new SessionChange.None()
        );
    }
}
