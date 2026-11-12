package org.coursework.network.session;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import lombok.Getter;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.NullParametersException;
import org.coursework.model.dto.user.Principal;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;

@Log4j2
public class Session implements Runnable, AutoCloseable {
	private final Socket clientSocket;
	private final RequestDispatcher requestDispatcher;
	@Getter
	private volatile Principal currentUser;
	private volatile boolean isRunning;
	private final SessionListener sessionListener;

	public Session(@NonNull Socket socket, @NonNull RequestDispatcher requestDispatcher, @NonNull SessionListener sessionListener) {
		this.clientSocket = socket;
		this.requestDispatcher = requestDispatcher;
		this.currentUser = null;
		this.isRunning = false;
		this.sessionListener = sessionListener;
	}

	@Override
	public void run() {
		try (ObjectInputStream input = new ObjectInputStream(clientSocket.getInputStream());
		    ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream())) {
			isRunning = true;
			while (isRunning) {
				try {
					Request request = (Request) input.readObject();
					RequestContext context = RequestContext.from(currentUser);
					if (request != null) {
						DispatchResult dispatchResult = requestDispatcher.dispatch(request, context);
						applySessionChange(dispatchResult);
						writeObjectToStream(output, dispatchResult.response());
					} else {
						log.warn("Ошибка чтения запроса: запрос null");
						writeObjectToStream(output, new Response(-1, false, "Невалидный запрос", null));
					}
				} catch (SocketTimeoutException e) {
					log.error("Превышено время ожидания " + clientSocket.getRemoteSocketAddress(), e);
					try {
						writeObjectToStream(output, new Response(-1, false, "Превышено время ожидания", null));
					} catch (IOException ignored) {
					}
					isRunning = false;
				} catch (IOException | ClassNotFoundException | RuntimeException e) {
					if (e instanceof EOFException) {
						isRunning = false;
						break;
					}
					log.error("Ошибка чтения запроса", e);
					writeObjectToStream(output, new Response(-1, false, "Ошибка чтения запроса", null));
					isRunning = false;
				}
			}
		} catch (EOFException e) {
			log.info("Клиент закрыл соединение: {}", clientSocket.getRemoteSocketAddress());
		} catch (IOException e) {
			log.error("Ошибка ввода-вывода при работе с клиентом {}", clientSocket.getRemoteSocketAddress(), e);
		} finally {
			close();
			sessionListener.onSessionClose(this);
		}
	}

	@Override
	public void close() {
		currentUser = null;
		isRunning = false;
		try {
			clientSocket.close();
		} catch (IOException ignored) {
		}
	}

	private void applySessionChange(DispatchResult dispatchResult) {
		if (dispatchResult.sessionChange() instanceof SessionChange.Authenticate) {
			currentUser = ((SessionChange.Authenticate) dispatchResult.sessionChange()).principal();
		}
		if (dispatchResult.sessionChange() instanceof SessionChange.Logout) {
			currentUser = null;
		}
		if (dispatchResult.sessionChange() instanceof SessionChange.Close) {
			isRunning = false;
		}
		if (dispatchResult.sessionChange() instanceof SessionChange.DeleteUser) {
			Principal deletedUser = ((SessionChange.DeleteUser) dispatchResult.sessionChange()).principal();
			if (currentUser != null && currentUser.id() == deletedUser.id()) {
				currentUser = null;
			}
			sessionListener.onUserDelete(deletedUser);
		}
	}

	private void writeObjectToStream(ObjectOutputStream output, Response response) throws IOException {
		if (output == null || response == null)
			throw new NullParametersException("Ошибка отправки запроса (null)");
		output.writeObject(response);
		output.flush();
		output.reset();
	}
}
