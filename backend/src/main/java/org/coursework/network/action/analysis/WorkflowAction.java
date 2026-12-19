package org.coursework.network.action.analysis;

import org.coursework.mapper.JsonSupport;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentWorkflow;

public record WorkflowAction(DocumentWorkflow workflow, DocumentMapper mapper, JsonSupport json) implements Action {
	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_ANALYSIS;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		var user = context.principal();
		if (request.operation() == Operation.GET_DOCUMENT_STATISTICS)
			return DispatchResult.success(request, "Статистика документов", json.write(workflow.statistics(user)));
		String key = mapper.readStorageKey(request);
		boolean ocr = mapper.readOcrRequired(request);
		Object result = switch (request.operation()) {
			case PREPARE_TEXT -> workflow.prepare(key, user, ocr, mapper.readRefreshText(request));
			case VALIDATE_FIELDS -> workflow.validate(key, user, ocr);
			case ANALYZE_DOCUMENT -> workflow.analyze(key, user, ocr, mapper.readMaxSentences(request));
			default -> throw new IllegalArgumentException("Неизвестная операция анализа");
		};
		return DispatchResult.success(request, "Операция выполнена", json.write(result));
	}
}
