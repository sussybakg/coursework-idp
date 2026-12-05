package org.coursework.network.action.report;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.mapper.report.ReportMapper;
import org.coursework.model.dto.report.ReportDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.report.ReportService;

@Log4j2
public class CreateReportAction implements Action {
	private final ReportService service;
	private final ReportMapper reportMapper;
	private final DocumentMapper documentMapper;

	public CreateReportAction(@NonNull ReportService service, @NonNull ReportMapper reportMapper, @NonNull DocumentMapper documentMapper) {
		this.service = service;
		this.reportMapper = reportMapper;
		this.documentMapper = documentMapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String storageKey = documentMapper.readStorageKey(request);
		boolean ocrRequired = documentMapper.readOcrRequired(request);
		ReportDTO report = service.create(context.principal(), storageKey, ocrRequired);
		log.info("Создан отчёт id = {} по документу storageKey = {}", report.id(), storageKey);
		return DispatchResult.success(request, "Отчёт создан", reportMapper.reportToJson(report));
	}

	@Override
	public Permission getPermission() {
		return Permission.CREATE_REPORT;
	}
}
