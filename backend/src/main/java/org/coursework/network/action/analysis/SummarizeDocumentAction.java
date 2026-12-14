package org.coursework.network.action.analysis;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.analysis.DocumentSummaryDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentAnalysisService;

@Log4j2
public class SummarizeDocumentAction implements Action {
	private final DocumentAnalysisService service;
	private final DocumentMapper mapper;

	public SummarizeDocumentAction(@NonNull DocumentAnalysisService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		boolean ocrRequired = mapper.readOcrRequired(request);
		int maxSentences = mapper.readMaxSentences(request);
		DocumentSummaryDTO summary = service.summarize(storageKey, context.principal(), ocrRequired, maxSentences);
		log.info("Суммаризирован документ storageKey = {}", storageKey);
		return DispatchResult.success(request, "Успешная суммаризация документа", mapper.summaryToJson(summary));
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_ANALYSIS;
	}
}
