package org.coursework.network.session;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.dispatch.RequestDispatcher;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.user.*;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

@Log4j2
public class Session implements Runnable {
    private final Socket clientSocket;
    private final RequestDispatcher requestDispatcher;
    private volatile Principal currentUser;
    private boolean isRunning;

    public Session(Socket socket, RequestDispatcher requestDispatcher) {
        this.clientSocket = socket;
        this.requestDispatcher = requestDispatcher;
        this.currentUser = null;
        this.isRunning = false;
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
                        if(dispatchResult.sessionChange() instanceof SessionChange.Authenticate){
                            currentUser = ((SessionChange.Authenticate) dispatchResult.sessionChange()).principal();
                        }
                        if(dispatchResult.sessionChange() instanceof SessionChange.Logout){
                            currentUser = null;
                        }
                        if(dispatchResult.sessionChange() instanceof SessionChange.Close){
                            isRunning = false;
                        }
                        output.writeObject(dispatchResult.response());
                        output.flush();
                    } else {
                        log.warn("Ошибка чтения запроса: запрос null");
                        output.writeObject(new Response(-1, false, "Невалидный запрос", null));
                        output.flush();
                    }
                } catch (IOException | ClassNotFoundException | RuntimeException e) {
                    log.error("Ошибка чтения запроса", e);
                    output.writeObject(new Response(-1, false, "Ошибка чтения запроса", null));
                    output.flush();
                    isRunning = false;
                }
            }
        } catch (IOException e) {
            log.error("Ошибка захвата потоков ввода / вывода", e);
        } finally {
            closeConnection();
        }
    }

    private void closeConnection(){
        try {
            clientSocket.close();
            currentUser = null;
            isRunning = false;
        } catch (IOException e) {
            log.error("Ошибка закрытия соединения", e);
        }
    }
}
