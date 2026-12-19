package org.coursework.network.action.analysis;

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
public class StartOcrAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;

	public StartOcrAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		service.startOcr(storageKey, context.principal());
		log.info("Начат OCR для документа storageKey = {}", storageKey);
		return DispatchResult.success(request, "Начат OCR для документа storageKey = " + storageKey, null);
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_ANALYSIS;
	}
}
