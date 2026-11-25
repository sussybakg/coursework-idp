package org.coursework.mapper.report;

import java.util.List;
import lombok.NonNull;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.report.ReportDTO;
import org.coursework.model.entity.document.Report;
import org.coursework.network.protocol.Request;

public class ReportMapper {
	private final JsonSupport json;

	public ReportMapper(@NonNull JsonSupport json) {
		this.json = json;
	}

	public long readReportId(Request request) {
		return json.requireLong(json.readObject(request), "id");
	}

	public ReportDTO toDto(Report report) {
		return new ReportDTO(report.getId(), report.getTitle(), report.getSourceStorageKey(), report.getSizeBytes(), report.getCreatedAt().toString());
	}

	public String reportToJson(ReportDTO report) {
		return json.write(report);
	}

	public String reportsToJson(List<ReportDTO> reports) {
		return json.write(reports);
	}
}
