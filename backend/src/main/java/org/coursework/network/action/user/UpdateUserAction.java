package org.coursework.network.action.user;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.access.NotAuthorizedException;
import org.coursework.exception.request.ValidationException;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.dto.user.UserDTO;
import org.coursework.model.enums.user.Role;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.user.UserService;
import org.coursework.validator.user.UserValidator;

@Log4j2
public class UpdateUserAction implements Action {
	private final UserService userService;
	private final UserMapper userMapper;
	private final UserValidator userValidator;

	public UpdateUserAction(@NonNull UserService userService, @NonNull UserMapper userMapper, @NonNull UserValidator userValidator) {
		this.userService = userService;
		this.userMapper = userMapper;
		this.userValidator = userValidator;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		if (!context.isAuthenticated()) {
			throw new NotAuthorizedException("Не удалось изменить пользователя: вызывающий пользователь не авторизован");
		}
		String username = userMapper.readUsername(request);
		Role role = userMapper.readRole(request, null);
		String password = userMapper.readPassword(request);
		String newUsername = userMapper.readNewUsername(request);
		if (role == null && password == null && newUsername == null) {
			throw new ValidationException("Не указано, что изменить: логин, роль или пароль");
		}
		if (newUsername != null) {
			userValidator.validateUsername(newUsername);
			if (context.principal().username().equals(username) && !newUsername.equals(username)) {
				throw new ValidationException("Нельзя изменить собственный логин");
			}
		}
		if (password != null) {
			userValidator.validatePassword(password);
		}
		if (role != null && context.principal().username().equals(username) && role != context.principal().role()) {
			throw new ValidationException("Нельзя изменить собственную роль");
		}
		if (context.principal().role() != Role.ADMIN && role == Role.ADMIN)
			throw new org.coursework.exception.access.NoPermissionException("Нельзя назначить роль администратора");
		UserDTO updated = context.principal().role() == Role.ADMIN ? userService.update(username, newUsername, role, password)
		    : userService.update(username, newUsername, role, password, context.principal().role());
		log.info("Изменён пользователь {}: роль = {}, пароль изменён = {}", username, role, password != null);
		return DispatchResult.withChange(request, "Пользователь " + updated.username() + " изменён", null,
		    new SessionChange.InvalidateUserSessions(updated.id()));
	}

	@Override
	public Permission getPermission() {
		return Permission.USER_MANAGE;
	}
}
