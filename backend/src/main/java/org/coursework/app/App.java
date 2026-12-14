package org.coursework.app;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.log4j.Log4j2;
import org.coursework.config.HibernateConfiguration;
import org.coursework.config.OcrConfig;
import org.coursework.config.ServerConfig;
import org.coursework.exception.ServerException;
import org.coursework.exception.system.BadEnvVariableException;
import org.coursework.mapper.JsonSupport;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.mapper.report.ReportMapper;
import org.coursework.mapper.user.UserMapper;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.network.action.Action;
import org.coursework.network.action.analysis.WorkflowAction;
import org.coursework.service.document.DocumentWorkflow;
import org.coursework.network.action.analysis.ClassifyDocumentAction;
import org.coursework.network.action.analysis.ExtractFieldsAction;
import org.coursework.network.action.analysis.ExtractTextAction;
import org.coursework.network.action.analysis.FindDuplicatesAction;
import org.coursework.network.action.analysis.StartOcrAction;
import org.coursework.network.action.analysis.SummarizeDocumentAction;
import org.coursework.network.action.audit.GetAuditLogAction;
import org.coursework.network.action.document.DeleteDocumentAction;
import org.coursework.network.action.document.DownloadDocumentByStorageKeyAction;
import org.coursework.network.action.document.FindAllDocumentsAction;
import org.coursework.network.action.document.GetDocumentStatusAction;
import org.coursework.network.action.document.UploadDocumentAction;
import org.coursework.network.action.report.CreateReportAction;
import org.coursework.network.action.report.DeleteReportAction;
import org.coursework.network.action.report.ExportReportAction;
import org.coursework.network.action.report.ListReportsAction;
import org.coursework.network.action.user.DeleteUserAction;
import org.coursework.network.action.user.DisconnectAction;
import org.coursework.network.action.user.ListUsersAction;
import org.coursework.network.action.user.LoginAction;
import org.coursework.network.action.user.UpdateUserAction;
import org.coursework.network.action.user.LogoutAction;
import org.coursework.network.action.user.RegisterAction;
import org.coursework.network.action.settings.OcrSettingsAction;
import org.coursework.network.dispatch.ExceptionTranslator;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Operation;
import org.coursework.network.server.Server;
import org.coursework.processing.analysis.classification.Classifier;
import org.coursework.processing.analysis.classification.KeywordClassifier;
import org.coursework.processing.analysis.fields.FieldExtractor;
import org.coursework.processing.analysis.fields.RegexFieldExtractor;
import org.coursework.processing.analysis.summary.TextRankSummarizer;
import org.coursework.processing.analysis.summary.Summarizer;
import org.coursework.processing.extractors.ImageOcrExtractor;
import org.coursework.processing.extractors.PdfOcrExtractor;
import org.coursework.processing.extractors.TextExtractorRegistry;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.report.ReportPdfRenderer;
import org.coursework.repository.audit.HibernateAuditRepository;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.repository.document.HibernateDocumentRepository;
import org.coursework.repository.reference.HibernateReferenceDataRepository;
import org.coursework.repository.reference.ReferenceDataRepository;
import org.coursework.repository.report.HibernateReportRepository;
import org.coursework.repository.report.ReportRepository;
import org.coursework.repository.settings.HibernateOcrSettingsRepository;
import org.coursework.repository.user.HibernateUserRepository;
import org.coursework.repository.user.UserRepository;
import org.coursework.security.RolePermissionRegistry;
import org.coursework.service.audit.AuditService;
import org.coursework.service.document.DocumentAnalysisService;
import org.coursework.service.document.DocumentService;
import org.coursework.service.document.DocumentTextService;
import org.coursework.service.document.OcrJobService;
import org.coursework.service.report.ReportService;
import org.coursework.service.settings.OcrSettingsService;
import org.coursework.service.user.UserService;
import org.coursework.storage.LocalDocumentStorage;
import org.coursework.storage.OrphanDocumentGC;
import org.coursework.validator.document.MetadataValidator;
import org.coursework.validator.user.UserValidator;
import org.hibernate.SessionFactory;

@Log4j2
public class App {
	private static final boolean GC_DRY_RUN = false;

	public static void main(String[] args) {
		ServerConfig serverConfig;
		OcrConfig ocrConfig;
		try {
			serverConfig = ServerConfig.get();
			ocrConfig = OcrConfig.get();
		} catch (BadEnvVariableException e) {
			throw new IllegalStateException("Ошибка чтения переменных окружения", e);
		}
		try (SessionFactory sessionFactory = HibernateConfiguration.get()) {
			Server server = createServer(sessionFactory, serverConfig, ocrConfig);
			Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));
			try {
				server.serve();
			} finally {
				server.shutdown();
			}
		}
	}

	private static Server createServer(SessionFactory sessionFactory, ServerConfig serverConfig, OcrConfig ocrConfig) {
		JsonSupport json = new JsonSupport();

		ReferenceDataRepository referenceData = new HibernateReferenceDataRepository(sessionFactory);
		referenceData.seed();
		RolePermissionRegistry permissions = new RolePermissionRegistry(referenceData.loadPermissions());
		AuditService auditService = new AuditService(new HibernateAuditRepository(sessionFactory));

		UserRepository userRepository = new HibernateUserRepository(sessionFactory, serverConfig.defaultUsername(), serverConfig.defaultPassword());
		userRepository.ensureDefaultAdmin();
		UserService userService = new UserService(userRepository);

		LocalDocumentStorage documentStorage = new LocalDocumentStorage(serverConfig.storageDir());
		DocumentRepository documentRepository = new HibernateDocumentRepository(sessionFactory);
		documentRepository.resetInterruptedProcessing();
		DocumentMapper documentMapper = new DocumentMapper(json);

		PaddleOcr paddleOcr = createOcr(ocrConfig);
		OcrSettingsService ocrSettings = new OcrSettingsService(new HibernateOcrSettingsRepository(sessionFactory), ocrConfig.settings());
		ImageOcrExtractor imageOcr = new ImageOcrExtractor(paddleOcr, ocrSettings::current);
		OcrJobService ocrJobService = new OcrJobService(documentRepository, documentStorage, Map.of(DocumentFormat.PDF,
		    new PdfOcrExtractor(paddleOcr, ocrSettings::current), DocumentFormat.JPG, imageOcr, DocumentFormat.PNG, imageOcr));
		DocumentService documentService = new DocumentService(documentRepository, documentStorage, documentMapper, ocrJobService);
		DocumentTextService textService = new DocumentTextService(documentService, documentRepository, documentStorage, new TextExtractorRegistry(serverConfig
		    .documentCharset()));
		FieldExtractor fieldExtractor = RegexFieldExtractor.withStandardRules();
		Classifier classifier = new KeywordClassifier();
		Summarizer summarizer = new TextRankSummarizer();
		DocumentAnalysisService analysisService = new DocumentAnalysisService(textService, documentService, documentRepository, fieldExtractor, classifier, summarizer);

		ReportRepository reportRepository = new HibernateReportRepository(sessionFactory);
		ReportMapper reportMapper = new ReportMapper(json);
		LocalDocumentStorage reportStorage = new LocalDocumentStorage(serverConfig.reportsDir());
		if (serverConfig.storageDir().startsWith(serverConfig.reportsDir()) || serverConfig.reportsDir().startsWith(serverConfig.storageDir()))
			throw new IllegalArgumentException("Хранилища документов и отчётов должны быть раздельными");
		ReportService reportService = new ReportService(reportRepository, reportStorage, analysisService, new ReportPdfRenderer(), reportMapper);

		Map<Operation, Action> actions = new EnumMap<>(Operation.class);
		actions.putAll(userActions(userService, new UserMapper(json), permissions));
		actions.putAll(documentActions(documentService, textService, analysisService, documentMapper));
		WorkflowAction workflow = new WorkflowAction(new DocumentWorkflow(documentService, textService, analysisService), documentMapper, json);
		for (Operation operation : List.of(Operation.ANALYZE_DOCUMENT, Operation.VALIDATE_FIELDS, Operation.GET_DOCUMENT_STATISTICS, Operation.PREPARE_TEXT))
			actions.put(operation, workflow);
		actions.putAll(reportActions(reportService, reportMapper, documentMapper));
		actions.put(Operation.GET_AUDIT_LOG, new GetAuditLogAction(auditService, json));
		OcrSettingsAction ocrSettingsAction = new OcrSettingsAction(ocrSettings, json);
		actions.put(Operation.GET_OCR_SETTINGS, ocrSettingsAction);
		actions.put(Operation.UPDATE_OCR_SETTINGS, ocrSettingsAction);
		RequestDispatcher dispatcher = new RequestDispatcher(actions, permissions, new ExceptionTranslator(), auditService, json);

		OrphanDocumentGC collector = new OrphanDocumentGC(documentRepository, documentStorage, serverConfig.storageGracePeriod(), serverConfig
		    .batchLimit(), GC_DRY_RUN);
		OrphanDocumentGC reportCollector = new OrphanDocumentGC(reportRepository::findAllStorageKeys, reportStorage, serverConfig.storageGracePeriod(),
		    serverConfig.batchLimit(), GC_DRY_RUN);
		ScheduledExecutorService gcScheduler = startGc(collector, serverConfig.gcFrequency());
		ScheduledExecutorService reportGcScheduler = startGc(reportCollector, serverConfig.gcFrequency());

		List<AutoCloseable> resources = List.of(gcScheduler::shutdownNow, reportGcScheduler::shutdownNow, ocrJobService, paddleOcr);
		return new Server(serverConfig.serverPort(), serverConfig.maxUsers(), serverConfig.soTimeout(), dispatcher, resources);
	}

	private static Map<Operation, Action> userActions(UserService userService, UserMapper userMapper, RolePermissionRegistry permissions) {
		UserValidator validator = new UserValidator();
		return Map.of(Operation.LOGIN, new LoginAction(userService, userMapper, validator, permissions), Operation.CREATE_USER,
		    new RegisterAction(userService, userMapper, validator), Operation.DISCONNECT, new DisconnectAction(), Operation.LOGOUT, new LogoutAction(),
		    Operation.DELETE_USER, new DeleteUserAction(userService, userMapper), Operation.GET_USER_LIST, new ListUsersAction(userService, userMapper),
		    Operation.UPDATE_USER, new UpdateUserAction(userService, userMapper, validator));
	}

	private static Map<Operation, Action> documentActions(DocumentService documents, DocumentTextService texts, DocumentAnalysisService analysis,
	    DocumentMapper mapper) {
		return Map.ofEntries(Map.entry(Operation.GET_UPLOAD_LIMIT, new org.coursework.network.action.document.GetUploadLimitAction()),
		    Map.entry(Operation.UPLOAD_DOCUMENT, new UploadDocumentAction(documents, mapper, new MetadataValidator())),
		    Map.entry(Operation.DELETE_DOCUMENT, new DeleteDocumentAction(documents, mapper)),
		    Map.entry(Operation.DOWNLOAD_DOCUMENT, new DownloadDocumentByStorageKeyAction(documents, mapper)),
		    Map.entry(Operation.GET_DOCUMENT_LIST, new FindAllDocumentsAction(documents, mapper)),
		    Map.entry(Operation.FIND_DUPLICATES, new FindDuplicatesAction(documents, mapper)),
		    Map.entry(Operation.GET_DOCUMENT_STATUS, new GetDocumentStatusAction(documents, mapper)),
		    Map.entry(Operation.START_OCR, new StartOcrAction(documents, mapper)), Map.entry(Operation.EXTRACT_TEXT, new ExtractTextAction(texts, mapper)),
		    Map.entry(Operation.EXTRACT_FIELDS, new ExtractFieldsAction(analysis, mapper)),
		    Map.entry(Operation.CLASSIFY_DOCUMENT, new ClassifyDocumentAction(analysis, mapper)),
		    Map.entry(Operation.SUMMARIZE_DOCUMENT, new SummarizeDocumentAction(analysis, mapper)));
	}

	private static Map<Operation, Action> reportActions(ReportService reports, ReportMapper reportMapper, DocumentMapper documentMapper) {
		return Map.of(Operation.CREATE_REPORT, new CreateReportAction(reports, reportMapper, documentMapper), Operation.GET_REPORT_LIST,
		    new ListReportsAction(reports, reportMapper), Operation.DOWNLOAD_REPORT, new ExportReportAction(reports, reportMapper), Operation.DELETE_REPORT,
		    new DeleteReportAction(reports, reportMapper));
	}

	private static PaddleOcr createOcr(OcrConfig ocrConfig) {
		try {
			return new PaddleOcr(ocrConfig);
		} catch (Exception e) {
			throw new ServerException("Не удалось создать экземпляр PaddleOcr", e);
		}
	}

	private static ScheduledExecutorService startGc(OrphanDocumentGC collector, long frequencyMinutes) {
		ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "orphan-document-gc");
			t.setDaemon(true);
			return t;
		});
		scheduler.scheduleWithFixedDelay(() -> {
			try {
				collector.collect();
			} catch (Exception e) {
				log.error("GC: ошибка прогона", e);
			}
		}, 1, frequencyMinutes, TimeUnit.MINUTES);
		return scheduler;
	}
}
