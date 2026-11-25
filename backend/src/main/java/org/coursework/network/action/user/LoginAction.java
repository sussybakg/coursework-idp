package org.coursework.network.action.user;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.UserAlreadyLoggedInException;
import org.coursework.exception.UserNotFoundException;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.dto.user.UserCredentials;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.user.UserService;
import org.coursework.validator.user.UserValidator;

@Log4j2
public class LoginAction implements Action {
	private final UserValidator userValidator;
	private final UserService userService;
	private final UserMapper userMapper;

	public LoginAction(@NonNull UserService userService, @NonNull UserMapper userMapper, @NonNull UserValidator userValidator) {
		this.userService = userService;
		this.userMapper = userMapper;
		this.userValidator = userValidator;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		if (context.isAuthenticated()) {
			throw new UserAlreadyLoggedInException("Не удалось выполнить вход: пользователь уже авторизован");
		}
		UserCredentials credentials = userMapper.readCredentials(request);
		userValidator.validateLogin(credentials);
		Principal principal = userService.authenticate(credentials.getUsername(), credentials.getPassword())
		    .orElseThrow(() -> new UserNotFoundException("Неверный логин или пароль"));
		log.info("Успешный вход в аккаунт с username = {}", credentials.getUsername());
		return DispatchResult.withChange(request, "Успешный логин", null, new SessionChange.Authenticate(principal));
	}

	@Override
	public Permission getPermission() {
		return Permission.LOGIN_LOGOUT_DISCONNECT;
	}
}
