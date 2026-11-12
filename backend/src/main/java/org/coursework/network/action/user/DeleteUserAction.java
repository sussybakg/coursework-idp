package org.coursework.network.action.user;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.NotAuthorizedException;
import org.coursework.exception.SelfDeleteException;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.dto.user.Principal;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.user.UserService;

@Log4j2
public class DeleteUserAction implements Action {
	private final UserService userService;
	private final UserMapper userMapper;

	public DeleteUserAction(@NonNull UserService userService, @NonNull UserMapper userMapper) {
		this.userService = userService;
		this.userMapper = userMapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String username = userMapper.readUsername(request);

		if (!context.isAuthenticated()) {
			throw new NotAuthorizedException("Не удалось удалить пользователя: вызывающий пользователь " + username + " не авторизован");
		}

		if (context.principal().username().equals(username)) {
			throw new SelfDeleteException("Не удалось удалить пользователя: удаление самого себя " + username);
		}

		Principal deletedUser = userService.deleteByUsername(username);
		log.info("Удален пользователь с username = {}", username);
		return new DispatchResult(new Response(request.getId(), true, "Успешно удален пользователь с username = "
		    + username, null), new SessionChange.DeleteUser(deletedUser));
	}

	@Override
	public Permission getPermission() {
		return Permission.USER_MANAGE;
	}
}
