package org.coursework.network.dispatch;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import lombok.NonNull;
import org.coursework.exception.ServerException;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.audit.AuditRecord;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.enums.user.Role;
import org.coursework.network.action.Action;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.security.RolePermissionRegistry;
import org.coursework.service.audit.AuditService;

public class RequestDispatcher {
	private static final String GUEST_NAME = "гость";
	private static final Set<Operation> SILENT = EnumSet.of(Operation.GET_UPLOAD_LIMIT, Operation.GET_DOCUMENT_STATUS, Operation.GET_DOCUMENT_LIST,
	    Operation.GET_REPORT_LIST, Operation.GET_AUDIT_LOG, Operation.GET_OCR_SETTINGS, Operation.DISCONNECT);

	private final Map<Operation, Action> actions;
	private final RolePermissionRegistry rolePermissionRegistry;
	private final ExceptionTranslator translator;
	private final AuditService auditService;
	private final JsonSupport json;

	public RequestDispatcher(@NonNull Map<Operation, Action> actions, @NonNull RolePermissionRegistry rolePermissionRegistry,
	    @NonNull ExceptionTranslator translator, @NonNull AuditService auditService, @NonNull JsonSupport json) {
		this.actions = Map.copyOf(actions);
		this.rolePermissionRegistry = rolePermissionRegistry;
		this.translator = translator;
		this.auditService = auditService;
		this.json = json;
	}

	public DispatchResult dispatch(Request request, RequestContext context) {
		DispatchResult result = route(request, context);
		Operation operation = request.operation();
		if (operation != null && !SILENT.contains(operation)) {
			audit(request, context, operation, result);
		}
		return result;
	}

	private void audit(Request request, RequestContext context, Operation operation, DispatchResult result) {
		Principal principal = context.principal();
		if (result.sessionChange() instanceof SessionChange.Authenticate authenticate) {
			principal = authenticate.principal();
		}
		Long userId = principal == null ? null : principal.id();
		String username = principal == null ? GUEST_NAME : principal.username();
		String target = json.peek(request, "storageKey", "username", "id");
		Response response = result.response();
		auditService.record(new AuditRecord(userId, username, operation.name(), target, response.success(), response.message()));
	}

	private DispatchResult route(Request request, RequestContext context) {
		Operation operation = request.operation();
		if (operation == null) {
			return translator.translate(request, "Не указана операция");
		}
		Action action = actions.get(operation);
		if (action == null) {
			return translator.translate(request, "Неизвестная операция");
		}
		Permission required = action.getPermission();
		if (required == null) {
			return translator.translate(request, "Внутренняя ошибка сервера",
			    new IllegalStateException("У действия " + action.getClass().getSimpleName() + " не указано требуемое право"));
		}
		Role clientRole = context.isAuthenticated() ? context.principal().role() : Role.GUEST;
		Set<Permission> permissions = rolePermissionRegistry.getPermissions(clientRole);
		if (!permissions.contains(required) || (!context.isAuthenticated() && required != Permission.LOGIN_LOGOUT_DISCONNECT)) {
			return translator.translate(request, "Недостаточно прав для выполнения операции");
		}
		try {
			return action.execute(request, context);
		} catch (ServerException e) {
			return translator.translate(request, e);
		} catch (Exception e) {
			return translator.translate(request, "Внутренняя ошибка сервера", e);
		}
	}
}
