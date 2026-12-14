package org.coursework.network.action.analysis;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentAnalysisService;

@Log4j2
public class ClassifyDocumentAction implements Action {
	private final DocumentAnalysisService service;
	private final DocumentMapper mapper;

	public ClassifyDocumentAction(@NonNull DocumentAnalysisService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = mapper.readStorageKey(request);
		boolean ocrRequired = mapper.readOcrRequired(request);
		Classification classification = service.classify(storageKey, context.principal(), ocrRequired);
		log.info("Классифицирован документ storageKey = {}", storageKey);
		return DispatchResult.success(request, "Успешная классификация документа", mapper.classificationToJson(classification));
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_ANALYSIS;
	}
}
