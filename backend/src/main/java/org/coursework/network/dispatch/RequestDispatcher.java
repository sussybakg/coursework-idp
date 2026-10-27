package org.coursework.network.dispatch;

import org.coursework.network.action.*;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.UserMapper;
import org.coursework.user.UserService;

import java.util.Map;

public class RequestDispatcher {
    private final Map<Operation, Action> actions;

    public RequestDispatcher(Map<Operation, Action> actions) {
        this.actions = actions;
    }

    public DispatchResult dispatch(Request request, RequestContext context) {
        Action action = actions.get(request.getOperation());

        if (action == null) {
            return new DispatchResult(new Response(
                    request.getId(),
                    false,
                    "Неизвестная операция",
                    null),
                    new SessionChange.None());
        }

        return action.execute(request, context);
    }

}
