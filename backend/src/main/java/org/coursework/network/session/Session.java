package org.coursework.network.session;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.user.dto.Principal;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;

@Log4j2
public class Session implements Runnable, AutoCloseable {
    private final Socket clientSocket;
    private final RequestDispatcher requestDispatcher;
    private volatile Principal currentUser;
    private volatile boolean isRunning;
    private final SessionListener sessionListener;

    public Session(Socket socket, RequestDispatcher requestDispatcher, SessionListener sessionListener) {
        this.clientSocket = socket;
        this.requestDispatcher = requestDispatcher;
        this.currentUser = null;
        this.isRunning = false;
        this.sessionListener = sessionListener;
    }

    @Override
    public void run() {
        try (
                ObjectInputStream input = new ObjectInputStream(clientSocket.getInputStream());
                ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream())
        ) {
            isRunning = true;
            while (isRunning) {
                try{
                    Request request = (Request) input.readObject();
                    RequestContext context = RequestContext.from(currentUser);
                    if(request != null){
                        DispatchResult dispatchResult = requestDispatcher.dispatch(request, context);
                        applySessionChange(dispatchResult);
                        writeObject(output, dispatchResult.response());
                    } else {
                        log.warn("Ошибка чтения запроса: запрос null");
                        writeObject(output, new Response(-1, false, "Невалидный запрос", null));
                    }
                } catch (SocketTimeoutException e) {
                    log.error("Превышено время ожидания " + clientSocket.getRemoteSocketAddress(), e);
                    writeObject(output, new Response(-1, false, "Превышено время ожидания", null));
                    isRunning = false;
                }
                catch (IOException | ClassNotFoundException | RuntimeException e) {
                    if (e instanceof EOFException) {
                        isRunning = false;
                        break;
                    }
                    log.error("Ошибка чтения запроса", e);
                    writeObject(output, new Response(-1, false, "Ошибка чтения запроса", null));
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
        } catch (IOException ignored) { }
    }

    private void applySessionChange(DispatchResult dispatchResult) {
        if(dispatchResult.sessionChange() instanceof SessionChange.Authenticate){
            currentUser = ((SessionChange.Authenticate) dispatchResult.sessionChange()).principal();
        }
        if(dispatchResult.sessionChange() instanceof SessionChange.Logout){
            currentUser = null;
        }
        if(dispatchResult.sessionChange() instanceof SessionChange.Close){
            isRunning = false;
        }
    }

    private void writeObject(ObjectOutputStream output, Response response) throws IOException{
        output.writeObject(response);
        output.flush();
    }

}
