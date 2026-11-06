package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.enums.Permission;
import org.coursework.user.mapper.UserMapper;
import org.coursework.user.service.UserService;

@Log4j2
public class DisconnectAction extends UserAction {
    public DisconnectAction(UserService userService, UserMapper userMapper) {
        super(userService, userMapper);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        log.info("Соединение с клиентом успешно разорвано");
        return new DispatchResult(new Response(request.getId(),
                true,
                "Соединение успешно разорвано",
                null),
                new SessionChange.Close());
    }

    @Override
    public Permission getPermission() {
        return Permission.LOGIN_LOGOUT_DISCONNECT;
    }
}
