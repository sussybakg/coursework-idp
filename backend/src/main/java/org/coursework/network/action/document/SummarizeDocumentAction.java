package org.coursework.network.action.document;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;

@Log4j2
public class SummarizeDocumentAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;

	public SummarizeDocumentAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		boolean ocrRequired = mapper.readOcrRequired(request);
		int maxSentences = mapper.readMaxSentences(request);
		var summary = service.summarize(storageKey, context.principal(), ocrRequired, maxSentences);
		log.info("Успешная суммаризация документа storageKey = {}", storageKey);
		return new DispatchResult(new Response(request.getId(), true, "Успешная суммаризация документа", mapper
		    .summaryToJson(summary)), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.BASIC_ANALYSIS;
	}
}