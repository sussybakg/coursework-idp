package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.dto.UserCredentials;
import org.coursework.user.entity.User;
import org.coursework.user.enums.Permission;
import org.coursework.user.service.UserService;
import org.coursework.user.mapper.UserMapper;
import org.coursework.user.validator.UserValidator;

@Log4j2
public class RegisterAction extends UserAction {
    protected final UserValidator userValidator;
    public RegisterAction(UserService userService, UserMapper userMapper, UserValidator userValidator) {
        super(userService, userMapper);
        this.userValidator = userValidator;
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        UserCredentials credentials = userMapper.readCredentials(request);
        userValidator.validate(credentials);

        User user = userService.save(credentials.getUsername(), credentials.getPassword());
        log.info("Зарегистрирован пользователь с username = {}", user.getUsername());
        return new DispatchResult(new Response(
                request.getId(),
                true,
                "Регистрация прошла успешно",
                String.valueOf(user.getId())),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.USER_MANAGE;
    }
}
