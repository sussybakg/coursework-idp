package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.UserNotFoundException;
import org.coursework.exception.UserAlreadyLoggedInException;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.dto.Principal;
import org.coursework.user.dto.UserCredentials;
import org.coursework.user.enums.Permission;
import org.coursework.user.service.UserService;
import org.coursework.user.mapper.UserMapper;

import java.util.Optional;

@Log4j2
public class LoginAction extends UserAction {
    public LoginAction(UserService userService, UserMapper userMapper) {
        super(userService, userMapper);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        if(context.isAuthenticated()) {
            throw new UserAlreadyLoggedInException("Не удалось выполнить вход: пользователь уже авторизован");
        }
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
                .orElseThrow(() -> new UserNotFoundException("Неверный логин или пароль"));
    }

    @Override
    public Permission getPermission() {
        return Permission.LOGIN_LOGOUT_DISCONNECT;
    }
}
