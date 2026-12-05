package org.coursework.network.server;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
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

@Log4j2
public class Server implements SessionListener {
	private final ThreadPoolExecutor threadPoolExecutor;
	private volatile ServerSocket serverSocket;
	private final int port;
	private final int soTimeout;
	private final RequestDispatcher requestDispatcher;
	private final List<AutoCloseable> resources;
	private final AtomicBoolean running;
	private final AtomicBoolean stopped;
	private final Set<Session> activeSessions;

	public Server(int port, int maxUsers, int soTimeout, @NonNull RequestDispatcher requestDispatcher, @NonNull List<AutoCloseable> resources) {
		threadPoolExecutor = new ThreadPoolExecutor(maxUsers, maxUsers, 0L, TimeUnit.MILLISECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.AbortPolicy());
		this.port = port;
		this.soTimeout = soTimeout;
		this.requestDispatcher = requestDispatcher;
		this.resources = List.copyOf(resources);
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
					sendError(clientSocket, "Сервер достиг лимита подключений");
					activeSessions.remove(newSession);
					clientSocket.close();
				} catch (Exception e) {
					log.error("Ошибка принятия запроса на соединение", e);
					activeSessions.remove(newSession);
					clientSocket.close();
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException("Не удалось запустить сервер на порту " + port, e);
		} finally {
			running.set(false);
		}
	}

	@Override
	public Set<Long> activeUserIds() {
		return activeSessions.stream().map(Session::getCurrentUser).filter(java.util.Objects::nonNull).map(Principal::id)
		    .collect(java.util.stream.Collectors.toUnmodifiableSet());
	}

	@Override
	public void onSessionClose(Session session) {
		activeSessions.remove(session);
	}

	@Override
	public void invalidateUserSessions(long userId) {
		for (Session session : activeSessions) {
			Principal principal = session.getCurrentUser();
			if (principal != null && principal.id() == userId) {
				session.close();
				activeSessions.remove(session);
			}
		}
	}

	private void sendError(Socket clientSocket, String message) {
		try (ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream())) {
			output.writeObject(new Response(-1, false, message, null));
			output.flush();
			output.reset();
		} catch (IOException e) {
			log.debug("Не удалось отправить уведомление клиенту", e);
		} finally {
			try {
				clientSocket.close();
			} catch (IOException ignored) {
			}
		}
	}

	public synchronized void shutdown() {
		if (!stopped.compareAndSet(false, true))
			return;
		running.set(false);

		if (serverSocket != null) {
			try {
				serverSocket.close();
			} catch (IOException ignored) {
			}
		}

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
			closeResources();
		}
	}

	private void closeResources() {
		for (AutoCloseable resource : resources) {
			try {
				resource.close();
			} catch (Exception e) {
				log.warn("Не удалось закрыть ресурс {}", resource, e);
			}
		}
	}
}
