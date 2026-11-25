package org.coursework.network.action.report;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.report.ReportMapper;
import org.coursework.model.dto.report.ReportContent;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.report.ReportService;

@Log4j2
public class ExportReportAction implements Action {
	private final ReportService service;
	private final ReportMapper mapper;

	public ExportReportAction(@NonNull ReportService service, @NonNull ReportMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		long id = mapper.readReportId(request);
		ReportContent content = service.export(id, context.principal());
		log.info("Выгружен отчёт id = {}", id);
		return DispatchResult.withPayload(request, "Отчёт выгружен", mapper.reportToJson(content.report()), content.content());
	}

	@Override
	public Permission getPermission() {
		return Permission.CREATE_REPORT;
	}
}
