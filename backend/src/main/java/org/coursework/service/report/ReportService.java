package org.coursework.service.report;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ReportNotFoundException;
import org.coursework.exception.StorageException;
import org.coursework.mapper.report.ReportMapper;
import org.coursework.model.dto.document.DocumentAnalysis;
import org.coursework.model.dto.report.NewReport;
import org.coursework.model.dto.report.ReportContent;
import org.coursework.model.dto.report.ReportData;
import org.coursework.model.dto.report.ReportDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.document.Document;
import org.coursework.model.entity.document.Report;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.analysis.ExtractedField;
import org.coursework.processing.analysis.FieldType;
import org.coursework.report.ReportPdfRenderer;
import org.coursework.repository.report.ReportRepository;
import org.coursework.service.document.DocumentAnalysisService;
import org.coursework.storage.DocumentStorage;

@Log4j2
public class ReportService {
	private static final int SUMMARY_SENTENCES = 10;
	private static final int MAX_TEXT_CHARS = 300_000;
	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru")).withZone(ZoneId
	    .systemDefault());

	private final ReportRepository repository;
	private final DocumentStorage storage;
	private final DocumentAnalysisService analysisService;
	private final ReportPdfRenderer renderer;
	private final ReportMapper mapper;

	public ReportService(@NonNull ReportRepository repository, @NonNull DocumentStorage storage, @NonNull DocumentAnalysisService analysisService,
	    @NonNull ReportPdfRenderer renderer, @NonNull ReportMapper mapper) {
		this.repository = repository;
		this.storage = storage;
		this.analysisService = analysisService;
		this.renderer = renderer;
		this.mapper = mapper;
	}

	public ReportDTO create(Principal principal, String documentKey, boolean ocrRequired) {
		DocumentAnalysis analysis = analysisService.analyze(documentKey, principal, ocrRequired, SUMMARY_SENTENCES);
		ReportData data = buildData(analysis, principal);
		byte[] pdf = renderer.render(data);

		String reportKey = storage.save(pdf);
		try {
			Report saved = repository.save(new NewReport(principal.id(), data.title(), documentKey, reportKey, pdf.length));
			return mapper.toDto(saved);
		} catch (RuntimeException e) {
			try {
				storage.delete(reportKey);
			} catch (StorageException ex) {
				log.warn("Файл отчёта не удалён после ошибки сохранения: {}", reportKey, ex);
			}
			throw e;
		}
	}

	public List<ReportDTO> findAll(Principal principal) {
		return repository.findAll(principal.id()).stream().map(mapper::toDto).toList();
	}

	public ReportContent export(long id, Principal principal) {
		Report report = repository.findById(id, principal.id()).orElseThrow(() -> new ReportNotFoundException("Отчёт не найден"));
		return new ReportContent(mapper.toDto(report), storage.read(report.getStorageKey()));
	}

	public void delete(long id, Principal principal) {
		String key = repository.delete(id, principal.id()).orElseThrow(() -> new ReportNotFoundException("Отчёт не найден"));
		try {
			storage.delete(key);
		} catch (StorageException e) {
			log.warn("Файл отчёта не удалён (останется в хранилище): {}", key, e);
		}
	}

	// ----- сборка данных для PDF -----

	private ReportData buildData(DocumentAnalysis a, Principal principal) {
		Document d = a.document();
		String text = a.text().text() == null ? "" : a.text().text();
		boolean truncated = text.length() > MAX_TEXT_CHARS;
		if (truncated) {
			text = text.substring(0, MAX_TEXT_CHARS);
		}
		List<ReportData.Property> properties = new ArrayList<>();
		properties.add(new ReportData.Property("Имя файла", d.getOriginalFilename()));
		properties.add(new ReportData.Property("Формат", d.getFormat().name()));
		properties.add(new ReportData.Property("Размер", sizeText(d.getSizeBytes())));
		properties.add(new ReportData.Property("SHA-256", d.getSha256()));
		properties.add(new ReportData.Property("Загружен", DATE_TIME.format(d.getUploadedAt())));
		properties.add(new ReportData.Property("Статус", statusName(d.getStatus())));

		List<ReportData.FieldRow> fields = a.fields().stream().map(f -> new ReportData.FieldRow(fieldTypeName(f), f.value(), f.label())).toList();
		String classification = typeName(a.classification().type()) + " (уверенность " + Math.round(a.classification().confidence() * 100) + "%)";

		return new ReportData("Отчёт по документу: " + d.getOriginalFilename(), DATE_TIME.format(Instant.now()), principal.username(), properties,
		    classification, a.summary(), fields, sourceName(a.text().source()), text, truncated);
	}

	private static String fieldTypeName(ExtractedField f) {
		FieldType type = f.type();
		if (type == null) {
			return "—";
		}
		return switch (type) {
			case DATE -> "Дата";
			case INN -> "ИНН";
			case AMOUNT -> "Сумма";
			case DOC_NUMBER -> "Номер документа";
		};
	}

	private static String typeName(DocumentType type) {
		if (type == null) {
			return "Не определён";
		}
		return switch (type) {
			case CONTRACT -> "Договор";
			case INVOICE -> "Счёт";
			case ACT -> "Акт";
			case WAYBILL -> "Накладная";
			case UNKNOWN -> "Не определён";
		};
	}

	private static String statusName(DocumentStatus status) {
		if (status == null) {
			return "—";
		}
		return switch (status) {
			case UPLOADED -> "Загружен";
			case PROCESSING -> "Обрабатывается";
			case PROCESSED -> "Обработан";
			case FAILED -> "Ошибка обработки";
		};
	}

	private static String sourceName(TextSource source) {
		return source == TextSource.OCR ? "распознавание OCR" : "текстовый слой файла";
	}

	private static String sizeText(long bytes) {
		if (bytes < 1024) {
			return bytes + " Б";
		}
		if (bytes < 1024 * 1024) {
			return String.format(Locale.forLanguageTag("ru"), "%.1f КБ", bytes / 1024.0);
		}
		return String.format(Locale.forLanguageTag("ru"), "%.1f МБ", bytes / (1024.0 * 1024.0));
	}
}
