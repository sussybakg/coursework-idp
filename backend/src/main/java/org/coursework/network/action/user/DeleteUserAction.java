package org.coursework.network.action.user;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.access.NotAuthorizedException;
import org.coursework.exception.user.SelfDeleteException;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.dto.user.Principal;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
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
			throw new NotAuthorizedException("Не удалось удалить пользователя: вызывающий пользователь не авторизован");
		}
		if (context.principal().username().equals(username)) {
			throw new SelfDeleteException("Не удалось удалить пользователя: удаление самого себя " + username);
		}
		Principal deletedUser = context.principal().role() == org.coursework.model.enums.user.Role.ADMIN ? userService.deleteByUsername(username)
		    : userService.deleteByUsername(username, context.principal().role());
		log.info("Удален пользователь с username = {}", username);
		return DispatchResult.withChange(request, "Успешно удален пользователь с username = " + username, null,
		    new SessionChange.InvalidateUserSessions(deletedUser.id()));
	}

	@Override
	public Permission getPermission() {
		return Permission.USER_MANAGE;
	}
}
