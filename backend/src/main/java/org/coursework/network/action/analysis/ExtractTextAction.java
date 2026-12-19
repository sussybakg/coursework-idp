package org.coursework.network.action.analysis;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentTextService;

@Log4j2
public class ExtractTextAction implements Action {
	private final DocumentTextService service;
	private final DocumentMapper mapper;

	public ExtractTextAction(@NonNull DocumentTextService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		boolean ocrRequired = mapper.readOcrRequired(request);
		DocumentTextDTO text = service.extractText(storageKey, context.principal(), ocrRequired, mapper.readRefreshText(request));
		log.info("Получен текст документа storageKey = {}", storageKey);
		return DispatchResult.success(request, "Текст документа получен", mapper.textToJson(text));
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_READ;
	}
}
