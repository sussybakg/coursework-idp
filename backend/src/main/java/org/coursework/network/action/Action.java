package org.coursework.network.action;

import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.Permission;

public interface Action {
    DispatchResult execute(Request request, RequestContext context);
    Permission getPermission();
}
