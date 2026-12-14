package org.coursework.network.action.document;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentStatusDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;

@Log4j2
public class GetDocumentStatusAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;

	public GetDocumentStatusAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		DocumentStatusDTO status = service.getDocumentStatus(storageKey, context.principal());
		log.debug("Статус документа storageKey = {}: {}", storageKey, status);
		return DispatchResult.success(request, "Успешное получение статуса документа", mapper.statusToJson(status));
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_ANALYSIS;
	}
}
