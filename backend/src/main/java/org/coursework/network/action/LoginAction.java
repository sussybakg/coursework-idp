package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ServerException;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.*;

import java.util.Optional;

@Log4j2
public class LoginAction extends UserAction {
    public LoginAction(UserService userService, UserMapper userMapper) {
        super(userService, userMapper);
    }
    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        Optional<Principal> principal = context.principal();
        if(principal.isPresent()) {
            return new DispatchResult(new Response(request.getId(),
                    false,
                    "Не удалось выполнить вход: пользователь уже авторизован",
                    null),
                    new SessionChange.None());
        }
        try {
            UserCredentials credentials = userMapper.readCredentials(request);
            Optional<Principal> principalOpt = userService.authenticate(credentials.getUsername(), credentials.getPassword());
            return principalOpt
                    .map(loginResult -> {
                        log.info("Успешный вход в аккаунт с username = {}", credentials.getUsername());
                        return new DispatchResult(new Response(request.getId(),
                        true,
                        "Успешный логин",
                        null),
                        new SessionChange.Authenticate(principalOpt.get()));
                    })
                    .orElseGet(() -> {
                        log.warn("Не удалось выполнить вход");
                        return failure(request, "Не удалось выполнить вход");
                    });
        } catch (ServerException e){
            log.error("Не удалось выполнить вход", e);
            return failure(request, "Не удалось выполнить вход");
        }
    }
}
