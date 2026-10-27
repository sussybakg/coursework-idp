package org.coursework.network.server;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.ServerException;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.session.Session;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

@Log4j2
public class Server {
    private final ExecutorService threadPool;
    private final int port;
    private final AtomicInteger currentUsers;
    private final int maxUsers;
    private final RequestDispatcher requestDispatcher;

    public Server(int port, int maxUsers, RequestDispatcher requestDispatcher) {
        this.port = port;
        this.maxUsers = maxUsers;
        this.requestDispatcher = requestDispatcher;
        this.threadPool = Executors.newFixedThreadPool(maxUsers);
        this.currentUsers = new AtomicInteger(0);
    }
    public void serve(){
        try(ServerSocket serverSocket = new ServerSocket(port)) {
            while(true){
                log.info("Ожидание соединений...");
                Socket clientSocket = serverSocket.accept();
                threadPool.execute(new Session(clientSocket, requestDispatcher));
                log.info("Принят запрос соединения от: {}", clientSocket.getInetAddress().getHostAddress());
            }
        } catch (RejectedExecutionException e) {
            log.error("Достигнут лимит соединений", e);
        } catch (Exception e){
            log.error("Ошибка принятия запроса на соединение", e);
        }
    }
}
