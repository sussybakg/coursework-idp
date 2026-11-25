package org.coursework.network.dispatch;

import java.util.Map;
import java.util.Set;
import lombok.NonNull;
import org.coursework.exception.ServerException;
import org.coursework.model.enums.user.Role;
import org.coursework.network.action.Action;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.security.RolePermissionRegistry;

public class RequestDispatcher {
	private final Map<Operation, Action> actions;
	private final RolePermissionRegistry rolePermissionRegistry;
	private final ExceptionTranslator translator;

	public RequestDispatcher(@NonNull Map<Operation, Action> actions, @NonNull RolePermissionRegistry rolePermissionRegistry,
	    @NonNull ExceptionTranslator translator) {
		this.actions = Map.copyOf(actions);
		this.rolePermissionRegistry = rolePermissionRegistry;
		this.translator = translator;
	}

	public DispatchResult dispatch(Request request, RequestContext context) {
		Operation operation = request.getOperation();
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
		if (!permissions.contains(required)) {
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
