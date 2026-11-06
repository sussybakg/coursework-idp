package org.coursework.app;

import lombok.extern.log4j.Log4j2;
import org.coursework.config.HibernateConfiguration;
import org.coursework.config.ServerConfig;
import org.coursework.document.repository.DocumentRepository;
import org.coursework.document.storage.DocumentStorage;
import org.coursework.document.repository.HibernateDocumentRepository;
import org.coursework.document.storage.LocalDocumentStorage;
import org.coursework.document.service.DocumentService;
import org.coursework.document.mapper.DocumentMapper;
import org.coursework.document.validator.MetadataValidator;
import org.coursework.exception.BadEnvVariableException;
import org.coursework.network.action.*;
import org.coursework.network.dispatch.ExceptionTranslator;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.dispatch.RolePermissionRegistry;
import org.coursework.network.protocol.Operation;
import org.coursework.network.server.Server;
import org.coursework.user.repository.HibernateUserRepository;
import org.coursework.user.repository.UserRepository;
import org.coursework.user.service.UserService;
import org.coursework.user.mapper.UserMapper;
import org.coursework.user.validator.UserValidator;
import org.hibernate.SessionFactory;

import java.util.Map;

@Log4j2
public class App {
    public static void main(String[] args) {
        ServerConfig serverConfig;
        try{
            serverConfig = new ServerConfig();
        } catch (BadEnvVariableException e){
            log.error("Ошибка чтения переменных окружения", e);
            return;
        }

        try (SessionFactory sessionFactory = HibernateConfiguration.create(serverConfig)) {
            Server server = createServer(sessionFactory, serverConfig);
            Runtime.getRuntime().addShutdownHook(
                    new Thread(server::shutdown)
            );
            server.serve();
        }
    }

    private static Server createServer(SessionFactory sessionFactory, ServerConfig serverConfig) {
        UserRepository userRepository = new HibernateUserRepository(sessionFactory, serverConfig.getDefaultUsername(), serverConfig.getDefaultPassword());
        userRepository.init();
        UserService userService = new UserService(userRepository);
        UserMapper userMapper = new UserMapper();
        UserValidator userValidator = new UserValidator();
        DocumentStorage documentStorage = new LocalDocumentStorage(serverConfig.getStorageDir());
        DocumentMapper documentMapper = new DocumentMapper();
        DocumentRepository documentRepository = new HibernateDocumentRepository(sessionFactory);
        DocumentService documentService = new DocumentService(documentRepository, documentStorage, documentMapper, serverConfig.getDocumentCharset());
        MetadataValidator metadataValidator = new MetadataValidator();
        Map <Operation, Action> actions = Map.of(
                Operation.LOGIN, new LoginAction(userService, userMapper),
                Operation.REGISTER, new RegisterAction(userService, userMapper, userValidator),
                Operation.DISCONNECT, new DisconnectAction(userService, userMapper),
                Operation.LOGOUT, new LogoutAction(userService, userMapper),
                Operation.DELETE_USER, new DeleteUserAction(userService, userMapper),
                Operation.UPLOAD_DOCUMENT, new UploadFileAction(documentService, documentMapper, metadataValidator),
                Operation.DELETE_DOCUMENT, new DeleteDocumentAction(documentService, documentMapper, metadataValidator),
                Operation.DOWNLOAD_DOCUMENT, new FindDocumentByStorageKeyAction(documentService, documentMapper, metadataValidator),
                Operation.GET_DOCUMENT_LIST, new FindAllDocumentsAction(documentService, documentMapper, metadataValidator),
                Operation.FIND_DUPLICATES, new FindDuplicatesAction(documentService, documentMapper, metadataValidator)
        );
        ExceptionTranslator translator = new ExceptionTranslator();
        RolePermissionRegistry rolePermissionRegistry = new RolePermissionRegistry();
        RequestDispatcher requestDispatcher = new RequestDispatcher(actions, rolePermissionRegistry, translator);
        int port = serverConfig.getServerPort();
        int maxUsers = serverConfig.getMaxUsers();
        int soTimeout = serverConfig.getSoTimeout();
        return new Server(port, maxUsers, soTimeout, requestDispatcher);
    }
}
