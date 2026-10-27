package org.coursework;

import lombok.extern.log4j.Log4j2;
import org.coursework.config.HibernateConfiguration;
import org.coursework.config.ServerConfig;
import org.coursework.exception.BadEnvVariableException;
import org.coursework.network.action.*;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Operation;
import org.coursework.network.server.Server;
import org.coursework.user.UserMapper;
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
            UserRepository userRepository = new UserRepository(sessionFactory);
            UserService userService = new UserService(userRepository);
            UserMapper userMapper = new UserMapper();
            Map <Operation, Action> actions = Map.of(
                    Operation.LOGIN, new LoginAction(userService, userMapper),
                    Operation.REGISTER, new RegisterAction(userService, userMapper),
                    Operation.DISCONNECT, new DisconnectAction(userService, userMapper),
                    Operation.LOGOUT, new LogoutAction(userService, userMapper)
            );
            RequestDispatcher requestDispatcher = new RequestDispatcher(actions);
            int port = serverConfig.getServerPort();
            int maxUsers = serverConfig.getMaxUsers();
            Server server = new Server(port, maxUsers, requestDispatcher);
            server.serve();
        }
    }
}
