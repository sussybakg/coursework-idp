package org.coursework.network.action.audit;

import lombok.NonNull;
import org.coursework.mapper.JsonSupport;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.audit.AuditService;

public class GetAuditLogAction implements Action {
	private final AuditService service;
	private final JsonSupport json;

	public GetAuditLogAction(@NonNull AuditService service, @NonNull JsonSupport json) {
		this.service = service;
		this.json = json;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		int limit = AuditService.DEFAULT_LIMIT;
		String requested = json.peek(request, "limit");
		if (requested != null) {
			try {
				limit = Integer.parseInt(requested);
			} catch (NumberFormatException ignored) {
				limit = AuditService.DEFAULT_LIMIT;
			}
		}
		return DispatchResult.success(request, "Журнал аудита", json.write(service.recent(limit)));
	}

	@Override
	public Permission getPermission() {
		return Permission.AUDIT_READ;
	}
}
