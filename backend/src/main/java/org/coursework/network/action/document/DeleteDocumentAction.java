package org.coursework.network.action.document;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;

@Log4j2
public class DeleteDocumentAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;

	public DeleteDocumentAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		service.delete(storageKey, context.principal());
		log.info("Удален документ с storageKey = {}", storageKey);
		return DispatchResult.success(request, "Удален документ с storageKey = " + storageKey, null);
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_DELETE;
	}
}
