package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.UserNotLoggedInException;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.Permission;
import org.coursework.user.Principal;
import org.coursework.user.UserMapper;
import org.coursework.user.UserService;

import java.util.Optional;

@Log4j2
public class LogoutAction extends UserAction {
    public LogoutAction(UserService userService, UserMapper userMapper) {
        super(userService, userMapper);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        if (context.isAuthenticated()) {
            log.info("Успешный выход из аккаунта {}", context.principal().username());
            return new DispatchResult(new Response(request.getId(),
                    true,
                    "Успешный выход из аккаунта",
                    null),
                    new SessionChange.Logout());
        } else {
            throw new UserNotLoggedInException("Выход из аккаунта не выполнен: пользователь не авторизован");
        }
    }

    @Override
    public Permission getPermission() {
        return Permission.LOGIN_LOGOUT_DISCONNECT;
    }
}
