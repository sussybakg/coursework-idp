package org.coursework.network.action.document;

import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentTextDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class ExtractTextAction implements Action {

	private final DocumentService service;
	private final DocumentMapper mapper;

	public ExtractTextAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		boolean ocrRequired = mapper.readOcrRequired(request);
		DocumentTextDTO text = service.extractText(storageKey, context.principal(), ocrRequired);
		log.info("Получен текст документа storageKey = {}", storageKey);
		return new DispatchResult(new Response(request.getId(), true, "Текст документа получен", mapper.textToJson(text)), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_READ;
	}
}
