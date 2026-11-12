package org.coursework.app;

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
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.mapper.user.UserMapper;
import org.coursework.network.action.*;
import org.coursework.network.action.document.*;
import org.coursework.network.action.user.*;
import org.coursework.network.dispatch.ExceptionTranslator;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Operation;
import org.coursework.network.server.Server;
import org.coursework.processing.analysis.*;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.repository.document.HibernateDocumentRepository;
import org.coursework.repository.user.HibernateUserRepository;
import org.coursework.repository.user.UserRepository;
import org.coursework.security.RolePermissionRegistry;
import org.coursework.service.document.DocumentService;
import org.coursework.service.user.UserService;
import org.coursework.storage.DocumentStorage;
import org.coursework.storage.LocalDocumentStorage;
import org.coursework.storage.OrphanDocumentGC;
import org.coursework.validator.document.MetadataValidator;
import org.coursework.validator.user.UserValidator;
import org.hibernate.SessionFactory;

@Log4j2
public class App {
	public static void main(String[] args) {

		ServerConfig serverConfig;
		try {
			serverConfig = ServerConfig.get();
		} catch (BadEnvVariableException e) {
			log.error("Ошибка чтения переменных окружения", e);
			return;
		}

		try (SessionFactory sessionFactory = HibernateConfiguration.get()) {
			Server server = createServer(sessionFactory, serverConfig);
			Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));
			server.serve();
		}
	}

	private static Server createServer(SessionFactory sessionFactory, ServerConfig serverConfig) {
		// все что связано с юзерами
        UserRepository userRepository = new HibernateUserRepository(sessionFactory, serverConfig.defaultUsername(), serverConfig.defaultPassword());
		userRepository.init();
		UserService userService = new UserService(userRepository);
		UserMapper userMapper = new UserMapper();
		UserValidator userValidator = new UserValidator();

        // круд документов
        DocumentStorage documentStorage = new LocalDocumentStorage(serverConfig.storageDir());
        DocumentMapper documentMapper = new DocumentMapper();
		DocumentRepository documentRepository = new HibernateDocumentRepository(sessionFactory);

        // сборщик мусора
        OrphanDocumentGC collector = new OrphanDocumentGC(documentRepository,
                (LocalDocumentStorage) documentStorage, ServerConfig.get().storageGracePeriod(),
                ServerConfig.get().batchLimit(), false);
        ScheduledExecutorService scheduler = initializeScheduler(collector);

        // извлечение текста и тд
        FieldExtractor fieldExtractor = new RegexFieldExtractor(StandardRules.all());
		Classifier classifier = new KeywordClassifier();
		OcrConfig ocrConfig = OcrConfig.get();
		PaddleOcr paddleOcr = initializeOcr(ocrConfig);
		DocumentService documentService = new DocumentService(documentRepository, documentStorage, documentMapper, fieldExtractor, classifier, serverConfig
		    .documentCharset(), paddleOcr);
		MetadataValidator metadataValidator = new MetadataValidator();

		// @formatter:off
        // сетевой слой
        Map<Operation, Action> actions = Map.ofEntries(
                Map.entry(Operation.LOGIN, new LoginAction(userService, userMapper, userValidator)),
                Map.entry(Operation.REGISTER, new RegisterAction(userService, userMapper, userValidator)),
                Map.entry(Operation.DISCONNECT, new DisconnectAction()),
                Map.entry(Operation.LOGOUT, new LogoutAction()),
                Map.entry(Operation.DELETE_USER, new DeleteUserAction(userService, userMapper)),
                Map.entry(Operation.UPLOAD_DOCUMENT, new UploadDocumentAction(documentService, documentMapper, metadataValidator)),
                Map.entry(Operation.DELETE_DOCUMENT, new DeleteDocumentAction(documentService, documentMapper, metadataValidator)),
                Map.entry(Operation.DOWNLOAD_DOCUMENT, new FindDocumentByStorageKeyAction(documentService, documentMapper, metadataValidator)),
                Map.entry(Operation.GET_DOCUMENT_LIST, new FindAllDocumentsAction(documentService, documentMapper)),
                Map.entry(Operation.FIND_DUPLICATES, new FindDuplicatesAction(documentService, documentMapper, metadataValidator)),
                Map.entry(Operation.EXTRACT_VALUES, new ExtractFieldsAction(documentService, documentMapper, metadataValidator)),
                Map.entry(Operation.CLASSIFY, new ClassifyDocumentAction(documentService, documentMapper, metadataValidator)));
        // @formatter:on
        ExceptionTranslator translator = new ExceptionTranslator();
		RolePermissionRegistry rolePermissionRegistry = new RolePermissionRegistry();
		RequestDispatcher requestDispatcher = new RequestDispatcher(actions, rolePermissionRegistry, translator);
		int port = serverConfig.serverPort();
		int maxUsers = serverConfig.maxUsers();
		int soTimeout = serverConfig.soTimeout();
		return new Server(port, maxUsers, soTimeout, requestDispatcher, scheduler);
	}

	private static PaddleOcr initializeOcr(OcrConfig ocrConfig) {
		try {
			return new PaddleOcr(ocrConfig);
		} catch (Exception e) {
			throw new ServerException("Не удалось создать экземпляр PaddleOcr");
		}
	}

    private static ScheduledExecutorService initializeScheduler(OrphanDocumentGC collector) {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "orphan-document-gc");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                collector.collect();
            } catch (Exception e) {
                log.error("GC: ошибка прогона: " + e.getMessage());
            }
        }, 1, 24 * 60, TimeUnit.MINUTES);

        return scheduler;
    }
}
