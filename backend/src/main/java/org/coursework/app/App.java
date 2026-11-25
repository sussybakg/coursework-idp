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
import org.coursework.exception.BadEnvVariableException;
import org.coursework.exception.ServerException;
import org.coursework.mapper.JsonSupport;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.mapper.report.ReportMapper;
import org.coursework.mapper.user.UserMapper;
import org.coursework.network.action.Action;
import org.coursework.network.action.document.*;
import org.coursework.network.action.report.*;
import org.coursework.network.action.user.*;
import org.coursework.network.dispatch.ExceptionTranslator;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Operation;
import org.coursework.network.server.Server;
import org.coursework.processing.analysis.Classifier;
import org.coursework.processing.analysis.FieldExtractor;
import org.coursework.processing.analysis.KeywordClassifier;
import org.coursework.processing.analysis.RegexFieldExtractor;
import org.coursework.processing.analysis.RegexKeywordSummarizer;
import org.coursework.processing.analysis.StandardRules;
import org.coursework.processing.analysis.Summarizer;
import org.coursework.processing.extractors.PdfOcrExtractor;
import org.coursework.processing.extractors.TextExtractorRegistry;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.report.ReportPdfRenderer;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.repository.document.HibernateDocumentRepository;
import org.coursework.repository.report.HibernateReportRepository;
import org.coursework.repository.report.ReportRepository;
import org.coursework.repository.user.HibernateUserRepository;
import org.coursework.repository.user.UserRepository;
import org.coursework.security.RolePermissionRegistry;
import org.coursework.service.document.DocumentAnalysisService;
import org.coursework.service.document.DocumentService;
import org.coursework.service.document.DocumentTextService;
import org.coursework.service.document.OcrJobService;
import org.coursework.service.report.ReportService;
import org.coursework.service.user.UserService;
import org.coursework.storage.LocalDocumentStorage;
import org.coursework.storage.OrphanDocumentGC;
import org.coursework.validator.document.MetadataValidator;
import org.coursework.validator.user.UserValidator;
import org.hibernate.SessionFactory;

/** Точка входа и корень композиции: здесь создаются и связываются все объекты сервера. */
@Log4j2
public class App {
	/** true: сборщик мусора только считает файлы-сироты, но не удаляет. */
	private static final boolean GC_DRY_RUN = false;

	public static void main(String[] args) {
		ServerConfig serverConfig;
		OcrConfig ocrConfig;
		try {
			serverConfig = ServerConfig.get();
			ocrConfig = OcrConfig.get();
		} catch (BadEnvVariableException e) {
			log.error("Ошибка чтения переменных окружения", e);
			return;
		}
		try (SessionFactory sessionFactory = HibernateConfiguration.get()) {
			Server server = createServer(sessionFactory, serverConfig, ocrConfig);
			Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));
			server.serve();
		}
	}

	private static Server createServer(SessionFactory sessionFactory, ServerConfig serverConfig, OcrConfig ocrConfig) {
		JsonSupport json = new JsonSupport();

		// пользователи
		UserRepository userRepository = new HibernateUserRepository(sessionFactory, serverConfig.defaultUsername(), serverConfig.defaultPassword());
		userRepository.ensureDefaultAdmin();
		UserService userService = new UserService(userRepository);

		// документы
		LocalDocumentStorage documentStorage = new LocalDocumentStorage(serverConfig.storageDir());
		DocumentRepository documentRepository = new HibernateDocumentRepository(sessionFactory);
		documentRepository.resetInterruptedProcessing();
		DocumentMapper documentMapper = new DocumentMapper(json);

		PaddleOcr paddleOcr = createOcr(ocrConfig);
		OcrJobService ocrJobService = new OcrJobService(documentRepository, documentStorage, new PdfOcrExtractor(paddleOcr));
		DocumentService documentService = new DocumentService(documentRepository, documentStorage, documentMapper, ocrJobService);
		DocumentTextService textService = new DocumentTextService(documentService, documentRepository, documentStorage,
		    new TextExtractorRegistry(serverConfig.documentCharset()));
		FieldExtractor fieldExtractor = new RegexFieldExtractor(StandardRules.all());
		Classifier classifier = new KeywordClassifier();
		Summarizer summarizer = new RegexKeywordSummarizer();
		DocumentAnalysisService analysisService = new DocumentAnalysisService(textService, documentService, documentRepository, fieldExtractor,
		    classifier, summarizer);

		// отчёты: файлы лежат в отдельной директории, чтобы сборщик мусора документов не принял их за сирот
		ReportRepository reportRepository = new HibernateReportRepository(sessionFactory);
		ReportMapper reportMapper = new ReportMapper(json);
		ReportService reportService = new ReportService(reportRepository, new LocalDocumentStorage(serverConfig.reportsDir()), analysisService,
		    new ReportPdfRenderer(), reportMapper);

		// сетевой слой
		Map<Operation, Action> actions = new EnumMap<>(Operation.class);
		actions.putAll(userActions(userService, new UserMapper(json)));
		actions.putAll(documentActions(documentService, textService, analysisService, documentMapper));
		actions.putAll(reportActions(reportService, reportMapper, documentMapper));
		RequestDispatcher dispatcher = new RequestDispatcher(actions, new RolePermissionRegistry(), new ExceptionTranslator());

		// сборщик мусора хранилища документов
		OrphanDocumentGC collector = new OrphanDocumentGC(documentRepository, documentStorage, serverConfig.storageGracePeriod(), serverConfig.batchLimit(),
		    GC_DRY_RUN);
		ScheduledExecutorService gcScheduler = startGc(collector, serverConfig.gcFrequency());

		// порядок закрытия: сначала планировщик, затем очередь OCR (дожидается текущей задачи) и только потом сама модель
		List<AutoCloseable> resources = List.of(gcScheduler::shutdown, ocrJobService, paddleOcr);
		return new Server(serverConfig.serverPort(), serverConfig.maxUsers(), serverConfig.soTimeout(), dispatcher, resources);
	}

	private static Map<Operation, Action> userActions(UserService userService, UserMapper userMapper) {
		UserValidator validator = new UserValidator();
		return Map.of(Operation.LOGIN, new LoginAction(userService, userMapper, validator), Operation.REGISTER,
		    new RegisterAction(userService, userMapper, validator), Operation.DISCONNECT, new DisconnectAction(), Operation.LOGOUT, new LogoutAction(),
		    Operation.DELETE_USER, new DeleteUserAction(userService, userMapper));
	}

	private static Map<Operation, Action> documentActions(DocumentService documents, DocumentTextService texts, DocumentAnalysisService analysis,
	    DocumentMapper mapper) {
		// @formatter:off
		return Map.ofEntries(
		    Map.entry(Operation.UPLOAD_DOCUMENT, new UploadDocumentAction(documents, mapper, new MetadataValidator())),
		    Map.entry(Operation.DELETE_DOCUMENT, new DeleteDocumentAction(documents, mapper)),
		    Map.entry(Operation.DOWNLOAD_DOCUMENT, new DownloadDocumentByStorageKeyAction(documents, mapper)),
		    Map.entry(Operation.GET_DOCUMENT_LIST, new FindAllDocumentsAction(documents, mapper)),
		    Map.entry(Operation.FIND_DUPLICATES, new FindDuplicatesAction(documents, mapper)),
		    Map.entry(Operation.GET_DOCUMENT_STATUS, new GetDocumentStatusAction(documents, mapper)),
		    Map.entry(Operation.START_OCR, new StartOcrAction(documents, mapper)),
		    Map.entry(Operation.EXTRACT_TEXT, new ExtractTextAction(texts, mapper)),
		    Map.entry(Operation.EXTRACT_VALUES, new ExtractFieldsAction(analysis, mapper)),
		    Map.entry(Operation.CLASSIFY, new ClassifyDocumentAction(analysis, mapper)),
		    Map.entry(Operation.SUMMARIZE, new SummarizeDocumentAction(analysis, mapper)));
		// @formatter:on
	}

	private static Map<Operation, Action> reportActions(ReportService reports, ReportMapper reportMapper, DocumentMapper documentMapper) {
		return Map.of(Operation.CREATE_REPORT, new CreateReportAction(reports, reportMapper, documentMapper), Operation.GET_REPORT_LIST,
		    new ListReportsAction(reports, reportMapper), Operation.EXPORT, new ExportReportAction(reports, reportMapper), Operation.DELETE_REPORT,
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
