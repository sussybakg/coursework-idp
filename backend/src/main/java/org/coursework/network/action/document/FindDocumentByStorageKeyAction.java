package org.coursework.network.action.document;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentContent;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;
import org.coursework.validator.document.MetadataValidator;

@Log4j2
public class FindDocumentByStorageKeyAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;
	private final MetadataValidator validator;

	public FindDocumentByStorageKeyAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper, @NonNull MetadataValidator validator) {
		this.service = service;
		this.mapper = mapper;
		this.validator = validator;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		DocumentContent documentContent = service.findByStorageKeyWithContent(storageKey, context.principal());
		String data = mapper.documentToJson(mapper.toDto(documentContent.document()));
		log.info("Найден документ с storageKey = {}", documentContent.document().getStorageKey());
		return new DispatchResult(new Response(request.getId(), true, "Найден документ с storageKey = " + storageKey, data, documentContent
		    .content()), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_READ;
	}
}
