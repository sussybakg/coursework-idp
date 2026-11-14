package org.coursework.network.action.user;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.dto.document.IdDTO;
import org.coursework.model.dto.user.UserCredentials;
import org.coursework.model.entity.user.User;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.user.UserService;
import org.coursework.validator.user.UserValidator;

@Log4j2
public class RegisterAction implements Action {
	private final UserValidator userValidator;
	private final UserService userService;
	private final UserMapper userMapper;

	public RegisterAction(@NonNull UserService userService, @NonNull UserMapper userMapper, @NonNull UserValidator userValidator) {
		this.userService = userService;
		this.userMapper = userMapper;
		this.userValidator = userValidator;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		UserCredentials credentials = userMapper.readCredentials(request);
		userValidator.validate(credentials);

		User user = userService.save(credentials.getUsername(), credentials.getPassword());
		log.info("Зарегистрирован пользователь с username = {}", user.getUsername());
		return new DispatchResult(new Response(request.getId(), true, "Регистрация прошла успешно", userMapper.idToJson(new IdDTO(user.getId()))), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.USER_MANAGE;
	}
}
