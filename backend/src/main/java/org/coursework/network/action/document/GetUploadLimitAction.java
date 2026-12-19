package org.coursework.network.action.document;

import org.coursework.config.ServerConfig;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;

public final class GetUploadLimitAction implements Action {
	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		return DispatchResult.success(request, "Предел размера файла", "{\"maxFileBytes\":" + ServerConfig.maxFileBytes() + "}");
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_CREATE;
	}
}
