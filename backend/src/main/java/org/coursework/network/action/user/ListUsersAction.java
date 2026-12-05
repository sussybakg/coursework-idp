package org.coursework.network.action.user;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.user.UserMapper;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.user.UserService;

@Log4j2
public class ListUsersAction implements Action {
	private final UserService userService;
	private final UserMapper userMapper;

	public ListUsersAction(@NonNull UserService userService, @NonNull UserMapper userMapper) {
		this.userService = userService;
		this.userMapper = userMapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		return DispatchResult.success(request, "Список пользователей получен", userMapper.usersToJson(userService.findAll().stream()
		    .map(user -> user.withActive(context.activeUserIds().contains(user.id()))).toList()));
	}

	@Override
	public Permission getPermission() {
		return Permission.USER_MANAGE;
	}
}
