package org.coursework.network.action.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.coursework.exception.access.NotAuthorizedException;
import org.coursework.exception.access.UserAlreadyLoggedInException;
import org.coursework.exception.access.UserNotLoggedInException;
import org.coursework.exception.request.ValidationException;
import org.coursework.exception.user.SelfDeleteException;
import org.coursework.exception.user.UserNotFoundException;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.dto.user.UserCredentials;
import org.coursework.model.dto.user.UserDTO;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.security.RolePermissionRegistry;
import org.coursework.service.user.UserService;
import org.coursework.validator.user.UserValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Action-классы для управления пользователями")
class UserActionsTest {

	@Mock
	UserService userService;
	@Mock
	UserMapper userMapper;
	@Mock
	UserValidator userValidator;
	@Mock
	RolePermissionRegistry permissions;

	private static final Principal ADMIN = new Principal(1, "admin", Role.ADMIN);
	private static final Principal BOB = new Principal(2, "bob", Role.USER);
	private static final Request REQUEST = new Request(7, Operation.GET_USER_LIST, "{}");

	private static User user(long id, String name, Role role) {
		RoleEntity re = new RoleEntity(role.name(), role.name(), java.util.Set.of());
		User u = User.builder().username(name).hashedPassword("h").roleEntity(re).build();
		try {
			var field = User.class.getDeclaredField("id");
			field.setAccessible(true);
			field.setLong(u, id);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
		return u;
	}

	@Test
	@DisplayName("ListUsersAction: возвращает JSON из mapper")
	void listUsers() {
		String lastLogin = "2026-12-06T09:30:00Z";
		when(userService.findAll()).thenReturn(List.of(new UserDTO(1, "admin", "ADMIN", null, lastLogin), new UserDTO(2, "bob", "USER")));
		when(userMapper.usersToJson(any())).thenReturn("[\"json\"]");
		ListUsersAction action = new ListUsersAction(userService, userMapper);

		DispatchResult result = action.execute(REQUEST, new RequestContext(ADMIN));

		assertTrue(result.response().success());
		assertEquals("[\"json\"]", result.response().data());
		verify(userMapper).usersToJson(List.of(new UserDTO(1, "admin", "ADMIN", true, lastLogin), new UserDTO(2, "bob", "USER", false, null)));
		assertEquals(Permission.USER_MANAGE, action.getPermission());
	}

	@Test
	@DisplayName("RegisterAction: валидирует и сохраняет пользователя")
	void register() {
		when(userMapper.readCredentials(any())).thenReturn(new UserCredentials("new", "pass"));
		when(userMapper.readRole(any(), eq(Role.USER))).thenReturn(Role.USER);
		when(userService.save(eq("new"), eq("pass"), eq(Role.USER))).thenReturn(user(5, "new", Role.USER));
		when(userMapper.idToJson(any())).thenReturn("{\"id\":5}");
		RegisterAction action = new RegisterAction(userService, userMapper, userValidator);

		DispatchResult result = action.execute(REQUEST, new RequestContext(ADMIN));

		assertTrue(result.response().success());
		verify(userValidator).validate(any(UserCredentials.class));
		verify(userService).save("new", "pass", Role.USER);
		assertEquals(Permission.USER_MANAGE, action.getPermission());
	}

	@Test
	void securityAdminCannotAssignAdminRole() {
		var securityAdmin = new Principal(3, "security", Role.SECURITY_ADMIN);
		when(userMapper.readCredentials(any())).thenReturn(new UserCredentials("new", "pass"));
		when(userMapper.readRole(any(), eq(Role.USER))).thenReturn(Role.ADMIN);
		RegisterAction action = new RegisterAction(userService, userMapper, userValidator);
		assertThrows(org.coursework.exception.access.NoPermissionException.class,
		    () -> action.execute(REQUEST, new RequestContext(securityAdmin)));
		org.mockito.Mockito.verifyNoInteractions(userService);
	}

	@Test
	@DisplayName("UpdateUserAction: без авторизации — NotAuthorizedException")
	void updateNotAuthorized() {
		UpdateUserAction action = new UpdateUserAction(userService, userMapper, userValidator);
		assertThrows(NotAuthorizedException.class, () -> action.execute(REQUEST, new RequestContext(null)));
	}

	@Test
	@DisplayName("UpdateUserAction: ничего не указано — ValidationException")
	void updateNothing() {
		when(userMapper.readUsername(any())).thenReturn("bob");
		when(userMapper.readRole(any(), eq(null))).thenReturn(null);
		when(userMapper.readPassword(any())).thenReturn(null);
		when(userMapper.readNewUsername(any())).thenReturn(null);
		UpdateUserAction action = new UpdateUserAction(userService, userMapper, userValidator);

		assertThrows(ValidationException.class, () -> action.execute(REQUEST, new RequestContext(ADMIN)));
	}

	@Test
	@DisplayName("UpdateUserAction: нельзя менять свой логин")
	void updateOwnLogin() {
		when(userMapper.readUsername(any())).thenReturn("admin");
		when(userMapper.readRole(any(), eq(null))).thenReturn(null);
		when(userMapper.readPassword(any())).thenReturn(null);
		when(userMapper.readNewUsername(any())).thenReturn("root");
		UpdateUserAction action = new UpdateUserAction(userService, userMapper, userValidator);

		assertThrows(ValidationException.class, () -> action.execute(REQUEST, new RequestContext(ADMIN)));
	}

	@Test
	@DisplayName("UpdateUserAction: успешное обновление")
	void updateOk() {
		when(userMapper.readUsername(any())).thenReturn("bob");
		when(userMapper.readRole(any(), eq(null))).thenReturn(Role.ADMIN);
		when(userMapper.readPassword(any())).thenReturn(null);
		when(userMapper.readNewUsername(any())).thenReturn(null);
		when(userService.update("bob", null, Role.ADMIN, null)).thenReturn(new UserDTO(2, "bob", "ADMIN"));
		UpdateUserAction action = new UpdateUserAction(userService, userMapper, userValidator);

		DispatchResult result = action.execute(REQUEST, new RequestContext(ADMIN));

		assertTrue(result.response().success());
		assertEquals(new SessionChange.InvalidateUserSessions(2), result.sessionChange());
		assertEquals(Permission.USER_MANAGE, action.getPermission());
	}

	@Test
	@DisplayName("DeleteUserAction: нельзя удалить себя — SelfDeleteException")
	void deleteSelf() {
		when(userMapper.readUsername(any())).thenReturn("admin");
		DeleteUserAction action = new DeleteUserAction(userService, userMapper);

		assertThrows(SelfDeleteException.class, () -> action.execute(REQUEST, new RequestContext(ADMIN)));
	}

	@Test
	@DisplayName("DeleteUserAction: успешное удаление возвращает SessionChange.InvalidateUserSessions")
	void deleteOk() {
		when(userMapper.readUsername(any())).thenReturn("bob");
		when(userService.deleteByUsername("bob")).thenReturn(BOB);
		DeleteUserAction action = new DeleteUserAction(userService, userMapper);

		DispatchResult result = action.execute(REQUEST, new RequestContext(ADMIN));

		assertTrue(result.response().success());
		assertInstanceOf(SessionChange.InvalidateUserSessions.class, result.sessionChange());
		assertEquals(Permission.USER_MANAGE, action.getPermission());
	}

	@Test
	@DisplayName("LoginAction: успешный вход возвращает Authenticate + permissions")
	void loginOk() {
		when(userMapper.readCredentials(any())).thenReturn(new UserCredentials("bob", "pass"));
		when(userService.authenticate("bob", "pass")).thenReturn(Optional.of(BOB));
		when(permissions.getPermissions(Role.USER)).thenReturn(java.util.Set.of(Permission.DOCUMENT_READ));
		LoginAction action = new LoginAction(userService, userMapper, userValidator, permissions);

		DispatchResult result = action.execute(REQUEST, new RequestContext(null));

		assertTrue(result.response().success());
		assertInstanceOf(SessionChange.Authenticate.class, result.sessionChange());
		assertTrue(result.response().data().contains("DOCUMENT_READ"));
		verify(userService).recordLogin(BOB.id());
		assertEquals(Permission.LOGIN_LOGOUT_DISCONNECT, action.getPermission());
	}

	@Test
	@DisplayName("LoginAction: неверный пароль — UserNotFoundException")
	void loginBadPassword() {
		when(userMapper.readCredentials(any())).thenReturn(new UserCredentials("bob", "bad"));
		when(userService.authenticate("bob", "bad")).thenReturn(Optional.empty());
		LoginAction action = new LoginAction(userService, userMapper, userValidator, permissions);

		assertThrows(UserNotFoundException.class, () -> action.execute(REQUEST, new RequestContext(null)));
	}

	@Test
	@DisplayName("LoginAction: уже авторизован под другим — UserAlreadyLoggedInException")
	void loginAlready() {
		when(userMapper.readCredentials(any())).thenReturn(new UserCredentials("bob", "pass"));
		when(userService.authenticate("bob", "pass")).thenReturn(Optional.of(BOB));
		LoginAction action = new LoginAction(userService, userMapper, userValidator, permissions);

		assertThrows(UserAlreadyLoggedInException.class, () -> action.execute(REQUEST, new RequestContext(ADMIN)));
	}

	@Test
	@DisplayName("LogoutAction: не авторизован — UserNotLoggedInException")
	void logoutNotAuthorized() {
		LogoutAction action = new LogoutAction();
		assertThrows(UserNotLoggedInException.class, () -> action.execute(REQUEST, new RequestContext(null)));
	}

	@Test
	@DisplayName("LogoutAction: успешный выход")
	void logoutOk() {
		LogoutAction action = new LogoutAction();
		DispatchResult result = action.execute(REQUEST, new RequestContext(BOB));

		assertTrue(result.response().success());
		assertInstanceOf(SessionChange.Logout.class, result.sessionChange());
		assertEquals(Permission.LOGIN_LOGOUT_DISCONNECT, action.getPermission());
	}

	@Test
	@DisplayName("DisconnectAction: всегда Close")
	void disconnect() {
		DisconnectAction action = new DisconnectAction();
		DispatchResult result = action.execute(REQUEST, new RequestContext(null));

		assertTrue(result.response().success());
		assertInstanceOf(SessionChange.Close.class, result.sessionChange());
		assertEquals(Permission.LOGIN_LOGOUT_DISCONNECT, action.getPermission());
	}
}
