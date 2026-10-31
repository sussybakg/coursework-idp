package org.coursework.network.action;

import lombok.extern.java.Log;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.NotAuthorizedException;
import org.coursework.exception.SelfDeleteException;
import org.coursework.exception.ServerException;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.Permission;
import org.coursework.user.UserCredentials;
import org.coursework.user.UserMapper;
import org.coursework.user.UserService;


@Log4j2
public class DeleteUserAction extends UserAction {
    public DeleteUserAction(UserService userService, UserMapper userMapper) {
        super(userService, userMapper);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        String username = userMapper.readUsername(request);

        if(!context.isAuthenticated()){
            throw new NotAuthorizedException("Не удалось удалить пользователя: вызывающий пользователь " + username + " не авторизован");
        }

        if(context.principal().username().equals(username)) {
            throw new SelfDeleteException("Не удалось удалить пользователя: удаление самого себя " + username);
        }

        userService.deleteByUsername(username);
        log.info("Удален пользователь с username = {}", username);
        return new DispatchResult(
                new Response(
                        request.getId(),
                        true,
                        "Успешно удален пользователь с username = " + username,
                        null
                ),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.USER_MANAGE;
    }
}
