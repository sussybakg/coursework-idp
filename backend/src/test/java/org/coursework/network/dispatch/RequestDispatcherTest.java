package org.coursework.network.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;

import org.coursework.exception.request.ValidationException;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.audit.AuditRecord;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.enums.user.Role;
import org.coursework.network.action.Action;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.security.RolePermissionRegistry;
import org.coursework.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RequestDispatcherTest {
	@Mock
	private Action action;
	@Mock
	private AuditService auditService;
	@Mock
	private JsonSupport json;
	@Mock
	private RolePermissionRegistry registry;

	private RequestDispatcher dispatcher;

	private static final Principal ADMIN = new Principal(1, "admin", Role.ADMIN);

	@BeforeEach
	void setUp() {
		dispatcher = new RequestDispatcher(Map.of(Operation.GET_USER_LIST, action, Operation.GET_DOCUMENT_LIST,
		    action), registry, new ExceptionTranslator(), auditService, json);
	}

	private static Request request(Operation operation) {
		return new Request(7, operation, null, null);
	}

	private void roleHas(Role role, Permission... permissions) {
		when(registry.getPermissions(role)).thenReturn(Set.of(permissions));
	}

	@Test
	void missingOperationIsRejected() {
		DispatchResult result = dispatcher.dispatch(request(null), new RequestContext(null));
		assertFalse(result.response().success());
		assertEquals("Не указана операция", result.response().message());
		assertEquals(7, result.response().id());
		verifyNoInteractions(auditService);
	}

	@Test
	void unknownOperationIsRejected() {
		DispatchResult result = dispatcher.dispatch(request(Operation.DELETE_DOCUMENT), new RequestContext(ADMIN));
		assertFalse(result.response().success());
		assertEquals("Неизвестная операция", result.response().message());
	}

	@Test
	void deniedWithoutPermission() {
		when(action.getPermission()).thenReturn(Permission.USER_MANAGE);
		roleHas(Role.USER, Permission.DOCUMENT_READ);

		DispatchResult result = dispatcher.dispatch(request(Operation.GET_USER_LIST), new RequestContext(new Principal(2, "bob", Role.USER)));

		assertFalse(result.response().success());
		assertEquals("Недостаточно прав для выполнения операции", result.response().message());
		verify(action, never()).execute(any(), any());
	}

	@Test
	void unauthenticatedClientIsTreatedAsGuest() {
		when(action.getPermission()).thenReturn(Permission.USER_MANAGE);
		roleHas(Role.GUEST, Permission.DOCUMENT_READ);

		DispatchResult result = dispatcher.dispatch(request(Operation.GET_USER_LIST), new RequestContext(null));

		assertEquals("Недостаточно прав для выполнения операции", result.response().message());
		ArgumentCaptor<AuditRecord> audit = ArgumentCaptor.forClass(AuditRecord.class);
		verify(auditService).record(audit.capture());
		assertEquals("гость", audit.getValue().username());
		assertEquals(null, audit.getValue().userId());
		assertFalse(audit.getValue().success());
	}

	@Test
	void allowedActionIsExecutedAndAudited() {
		RequestContext context = new RequestContext(ADMIN);
		Request request = request(Operation.GET_USER_LIST);
		DispatchResult expected = DispatchResult.success(request, "ok", "[]");
		when(action.getPermission()).thenReturn(Permission.USER_MANAGE);
		when(action.execute(request, context)).thenReturn(expected);
		roleHas(Role.ADMIN, Permission.USER_MANAGE);

		DispatchResult result = dispatcher.dispatch(request, context);

		assertSame(expected, result);
		ArgumentCaptor<AuditRecord> audit = ArgumentCaptor.forClass(AuditRecord.class);
		verify(auditService).record(audit.capture());
		assertEquals(new AuditRecord(1L, "admin", "GET_USER_LIST", null, true, "ok"), audit.getValue());
	}

	@Test
	void silentOperationsAreNotAudited() {
		RequestContext context = new RequestContext(ADMIN);
		Request request = request(Operation.GET_DOCUMENT_LIST);
		when(action.getPermission()).thenReturn(Permission.DOCUMENT_READ);
		when(action.execute(request, context)).thenReturn(DispatchResult.success(request, "ok", "[]"));
		roleHas(Role.ADMIN, Permission.DOCUMENT_READ);

		assertTrue(dispatcher.dispatch(request, context).response().success());
		verifyNoInteractions(auditService);
	}

	@Test
	void serverExceptionBecomesFailureWithItsMessage() {
		RequestContext context = new RequestContext(ADMIN);
		Request request = request(Operation.GET_USER_LIST);
		when(action.getPermission()).thenReturn(Permission.USER_MANAGE);
		when(action.execute(request, context)).thenThrow(new ValidationException("Логин не указан"));
		roleHas(Role.ADMIN, Permission.USER_MANAGE);

		DispatchResult result = dispatcher.dispatch(request, context);

		assertFalse(result.response().success());
		assertEquals("Логин не указан", result.response().message());
	}

	@Test
	void unexpectedExceptionIsHiddenBehindGenericMessage() {
		RequestContext context = new RequestContext(ADMIN);
		Request request = request(Operation.GET_USER_LIST);
		when(action.getPermission()).thenReturn(Permission.USER_MANAGE);
		when(action.execute(request, context)).thenThrow(new IllegalStateException("secret details"));
		roleHas(Role.ADMIN, Permission.USER_MANAGE);

		DispatchResult result = dispatcher.dispatch(request, context);

		assertFalse(result.response().success());
		assertEquals("Внутренняя ошибка сервера", result.response().message());
	}

	@Test
	void actionWithoutPermissionIsInternalError() {
		when(action.getPermission()).thenReturn(null);
		DispatchResult result = dispatcher.dispatch(request(Operation.GET_USER_LIST), new RequestContext(ADMIN));
		assertEquals("Внутренняя ошибка сервера", result.response().message());
	}

	@Test
	void loginIsAuditedUnderTheNewUser() {
		RequestContext context = new RequestContext(null);
		Request request = request(Operation.GET_USER_LIST);
		Principal logged = new Principal(9, "alice", Role.USER);
		when(action.getPermission()).thenReturn(Permission.LOGIN_LOGOUT_DISCONNECT);
		when(action.execute(request, context)).thenReturn(DispatchResult.withChange(request, "ok", null, new SessionChange.Authenticate(logged)));
		roleHas(Role.GUEST, Permission.LOGIN_LOGOUT_DISCONNECT);

		dispatcher.dispatch(request, context);

		ArgumentCaptor<AuditRecord> audit = ArgumentCaptor.forClass(AuditRecord.class);
		verify(auditService).record(audit.capture());
		assertEquals(9L, audit.getValue().userId());
		assertEquals("alice", audit.getValue().username());
	}

	@Test
	void anonymousSessionCannotUseAuthenticatedGuestPermissions() {
		when(action.getPermission()).thenReturn(Permission.DOCUMENT_READ);
		roleHas(Role.GUEST, Permission.DOCUMENT_READ);
		var result = dispatcher.dispatch(request(Operation.GET_DOCUMENT_LIST), new RequestContext(null));
		assertFalse(result.response().success());
		assertEquals("Недостаточно прав для выполнения операции", result.response().message());
	}
}
