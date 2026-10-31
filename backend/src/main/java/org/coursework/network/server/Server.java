package org.coursework.network.server;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.session.Session;
import org.coursework.network.session.SessionListener;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Log4j2
public class Server implements SessionListener {
    private final ThreadPoolExecutor executor;
    private ServerSocket serverSocket;
    private final int port;
    private final int soTimeout;
    private final RequestDispatcher requestDispatcher;
    private final AtomicBoolean running;
    private final AtomicBoolean stopped;
    private final Set<Session> activeSessions;

    public Server(int port, int maxUsers, int soTimeout, RequestDispatcher requestDispatcher) {
        executor = new ThreadPoolExecutor(maxUsers, maxUsers, 0L, TimeUnit.MILLISECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.AbortPolicy());
        this.port = port;
        this.soTimeout = soTimeout;
        this.requestDispatcher = requestDispatcher;
        this.serverSocket = null;
        this.running = new AtomicBoolean(false);
        this.stopped = new AtomicBoolean(false);
        this.activeSessions = ConcurrentHashMap.newKeySet();
    }

    public void serve() {
        try {
            serverSocket = new ServerSocket(port);
            running.set(true);
            while (running.get()) {
                Socket clientSocket;
                try {
                    clientSocket = serverSocket.accept();
                    clientSocket.setSoTimeout(soTimeout);
                } catch (SocketException e) {
                    if (!running.get()) {
                        log.info("Сервер остановлен, accept() прерван");
                    } else {
                        log.error("Сокет сервера неожиданно закрыт", e);
                    }
                    break;
                } catch (IOException e) {
                    if (!running.get()) break;
                    log.error("Ошибка accept()", e);
                    continue;
                }

                Session newSession = new Session(clientSocket, requestDispatcher, this);

                try {
                    activeSessions.add(newSession);
                    executor.execute(newSession);
                    log.info("Принят запрос соединения от: {}", clientSocket.getInetAddress().getHostAddress());
                } catch (RejectedExecutionException e) {
                    log.warn("Достигнут лимит соединений, отклонён клиент: {}", clientSocket.getRemoteSocketAddress());
                    activeSessions.remove(newSession);
                    clientSocket.close();
                } catch (Exception e) {
                    log.error("Ошибка принятия запроса на соединение", e);
                    activeSessions.remove(newSession);
                    clientSocket.close();
                }
            }
        } catch (IOException e) {
            if (running.get()) log.error("Не удалось запустить сервер", e);
        } finally {
            running.set(false);
        }
    }

    @Override
    public void onSessionClose(Session session){
        activeSessions.remove(session);
    }

    public void shutdown(){
        if (stopped.get()) return;
        stopped.set(true);
        running.set(false);

        if(serverSocket != null){
            try {
                serverSocket.close();
            } catch (IOException ignored) { }
        }

        executor.shutdown();
        activeSessions.forEach(Session::close);

        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
