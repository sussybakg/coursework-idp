package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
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
        Optional<Principal> principal = context.principal();
        if (principal.isPresent()) {
            log.info("Успешный выход из аккаунта {}", principal.get().username());
            return new DispatchResult(new Response(request.getId(),
                    true,
                    "Успешный выход из аккаунта",
                    null),
                    new SessionChange.Logout());
        } else {
            log.warn("Выход из аккаунта не выполнен: пользователь не авторизован");
            return failure(request, "Выход из аккаунта не выполнен: пользователь не авторизован");
        }
    }
}
