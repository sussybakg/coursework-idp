package org.coursework.network.action;

import lombok.extern.java.Log;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ServerException;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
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
        try{
            UserCredentials credentials = userMapper.readCredentials(request);

            if(context.principal().isPresent() && context.principal().get().username().equals(credentials.getUsername())) {
                log.warn("Не удалось удалить пользователя: удаление самого себя {}", credentials.getUsername());
                failure(request, "Попытка удаления самого себя");
            }

            userService.deleteByUsername(credentials.getUsername());
            log.info("Удален пользователь с username = {}", credentials.getUsername());
            return new DispatchResult(
                    new Response(
                            request.getId(),
                            true,
                            "Успешно удален пользователь с username = " + credentials.getUsername(),
                            null
                    ),
                    new SessionChange.None());
        } catch(ServerException e){
            log.error("Не удалось удалить пользователя", e);
            return failure(request, "Не удалось удалить пользователя");
        }
    }
}
