package org.coursework.network.server;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.model.dto.user.Principal;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.Session;
import org.coursework.network.session.SessionListener;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.service.document.OcrJobService;

@Log4j2
public class Server implements SessionListener {
	private final ThreadPoolExecutor threadPoolExecutor;
	private ServerSocket serverSocket;
	private final int port;
	private final int soTimeout;
	private final RequestDispatcher requestDispatcher;
    private final ScheduledExecutorService gcScheduler;
    private final OcrJobService ocrJobService;
	private final AtomicBoolean running;
	private final AtomicBoolean stopped;
	private final Set<Session> activeSessions;

	public Server(int port, int maxUsers, int soTimeout, @NonNull RequestDispatcher requestDispatcher, @NonNull ScheduledExecutorService gcScheduler, OcrJobService ocrJobService) {
		threadPoolExecutor = new ThreadPoolExecutor(maxUsers, maxUsers, 0L, TimeUnit.MILLISECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.AbortPolicy());
		this.port = port;
		this.soTimeout = soTimeout;
		this.requestDispatcher = requestDispatcher;
        this.gcScheduler = gcScheduler;
        this.ocrJobService = ocrJobService;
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
					if (!running.get())
						break;
					log.error("Ошибка accept()", e);
					continue;
				}

				Session newSession = new Session(clientSocket, requestDispatcher, this);

				try {
					activeSessions.add(newSession);
					threadPoolExecutor.execute(newSession);
					log.info("Принят запрос соединения от: {}", clientSocket.getInetAddress().getHostAddress());
				} catch (RejectedExecutionException e) {
					log.warn("Достигнут лимит соединений, отклонён клиент: {}", clientSocket.getRemoteSocketAddress());
					rejectConnection(clientSocket);
					activeSessions.remove(newSession);
					clientSocket.close();
				} catch (Exception e) {
					log.error("Ошибка принятия запроса на соединение", e);
					activeSessions.remove(newSession);
					clientSocket.close();
				}
			}
		} catch (IOException e) {
			if (running.get())
				log.error("Не удалось запустить сервер", e);
		} finally {
			running.set(false);
		}
	}

	@Override
	public void onSessionClose(Session session) {
		activeSessions.remove(session);
	}

	@Override
	public void onUserDelete(Principal principal) {
		activeSessions.stream().filter(session -> session.getCurrentUser() != null && session.getCurrentUser().id() == principal.id()).toList()
		    .forEach(session -> {
			    session.close();
			    activeSessions.remove(session);
		    });
	}

	private void rejectConnection(Socket clientSocket) {
		try (ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream())) {

			output.writeObject(new Response(-1, false, "Сервер достиг лимита подключений", null));
			output.flush();
			output.reset();
		} catch (IOException e) {
			log.debug("Не удалось отправить уведомление об отказе клиенту", e);
		} finally {
			try {
				clientSocket.close();
			} catch (IOException ignored) {
			}
		}
	}

	public void shutdown() {
		if (stopped.get())
			return;

		stopped.set(true);
		running.set(false);

		if (serverSocket != null) {
			try {
				serverSocket.close();
			} catch (IOException ignored) {
			}
		}

        gcScheduler.shutdown();

		threadPoolExecutor.shutdown();
		activeSessions.forEach(Session::close);

		try {
			if (!threadPoolExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
				threadPoolExecutor.shutdownNow();
			}
		} catch (InterruptedException e) {
			threadPoolExecutor.shutdownNow();
			Thread.currentThread().interrupt();
		} finally {
            ocrJobService.close();
        }
	}
}
