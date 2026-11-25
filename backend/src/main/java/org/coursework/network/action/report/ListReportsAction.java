package org.coursework.network.action.report;

import lombok.NonNull;
import org.coursework.mapper.report.ReportMapper;
import org.coursework.model.dto.report.ReportDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.report.ReportService;

import java.util.List;

public class ListReportsAction implements Action {
	private final ReportService service;
	private final ReportMapper mapper;

	public ListReportsAction(@NonNull ReportService service, @NonNull ReportMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		List<ReportDTO> reports = service.findAll(context.principal());
		return DispatchResult.success(request, "Отчётов: " + reports.size(), mapper.reportsToJson(reports));
	}

	@Override
	public Permission getPermission() {
		return Permission.CREATE_REPORT;
	}
}
