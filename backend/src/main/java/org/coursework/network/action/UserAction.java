package org.coursework.network.action;

import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.user.mapper.UserMapper;
import org.coursework.user.service.UserService;

public abstract class UserAction implements Action {
    protected final UserService userService;
    protected final UserMapper userMapper;

    public UserAction(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @Override
    public abstract DispatchResult execute(Request request, RequestContext context);
}
