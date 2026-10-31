package org.coursework;

import lombok.extern.log4j.Log4j2;
import org.coursework.config.HibernateConfiguration;
import org.coursework.config.ServerConfig;
import org.coursework.exception.BadEnvVariableException;
import org.coursework.network.action.*;
import org.coursework.network.dispatch.ExceptionTranslator;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.dispatch.RolePermissionRegistry;
import org.coursework.network.protocol.Operation;
import org.coursework.network.server.Server;
import org.coursework.user.UserMapper;
import org.coursework.user.HibernateUserRepository;
import org.coursework.user.UserRepository;
import org.coursework.user.UserService;
import org.hibernate.SessionFactory;

import java.util.Map;

@Log4j2
public class Main {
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
        UserRepository userRepository = new HibernateUserRepository(sessionFactory);
        userRepository.init();
        UserService userService = new UserService(userRepository);
        UserMapper userMapper = new UserMapper();
        Map <Operation, Action> actions = Map.of(
                Operation.LOGIN, new LoginAction(userService, userMapper),
                Operation.REGISTER, new RegisterAction(userService, userMapper),
                Operation.DISCONNECT, new DisconnectAction(userService, userMapper),
                Operation.LOGOUT, new LogoutAction(userService, userMapper),
                Operation.DELETE_USER, new DeleteUserAction(userService, userMapper)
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
