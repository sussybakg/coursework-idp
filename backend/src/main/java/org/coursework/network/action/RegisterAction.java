package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ServerException;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.*;

@Log4j2
public class RegisterAction extends UserAction {
    public RegisterAction(UserService userService, UserMapper userMapper) {
        super(userService, userMapper);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        try {
            UserCredentials credentials = userMapper.readCredentials(request);

            User user = userService.save(credentials.getUsername(), credentials.getPassword());
            log.info("Зарегистрирован пользователь с username = {}", user.getUsername());
            return new DispatchResult(new Response(
                    request.getId(),
                    true,
                    "Регистрация прошла успешно",
                    String.valueOf(user.getId())),
                    new SessionChange.None());
        } catch (ServerException e) {
            log.error("Не удалось зарегистрировать пользователя", e);
            return failure(request, "Не удалось зарегистрироваться");
        }
    }
}
