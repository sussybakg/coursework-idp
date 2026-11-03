package org.coursework.network.action;

import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.user.enums.Permission;

public interface Action {
    DispatchResult execute(Request request, RequestContext context);
    Permission getPermission();
}
