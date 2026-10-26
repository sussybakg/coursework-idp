package org.coursework.network;

import lombok.Setter;
import org.coursework.mapper.UserMapper;
import org.coursework.user.*;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class Session implements Runnable {
    private final Socket clientSocket;
    private final UserController userController;
    private final RequestDispatcher requestDispatcher;
    @Setter
    private Principal currentUser;

    public Session(Socket socket) {
        this.clientSocket = socket;
        this.userController = new UserController();
        this.requestDispatcher = new RequestDispatcher();
        this.currentUser = null;
    }

    @Override
    public void run() {
        try (
                ObjectInputStream input = new ObjectInputStream(clientSocket.getInputStream());
                ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream())
        ) {
            boolean isRunning = true;
            while (isRunning) {
                try{
                    Request request = (Request) input.readObject();
                    if(request != null){
                        DispatchResult dispatchResult = requestDispatcher.dispatch(request, this);
                        output.writeObject(dispatchResult.response());
                        if(dispatchResult.closeConnection()){
                            closeConnection();
                        }
                        output.flush();
                    } else {
                        Response errorResponse = new Response(-1, false, "Received invalid object", null);
                        output.writeObject(errorResponse);
                        output.flush();
                    }
                } catch (IOException | ClassNotFoundException e) {

                }
            }
        } catch (IOException e) {

        } finally {
            closeConnection();
        }
    }

    private void closeConnection(){
        try {
            clientSocket.close();
        } catch (IOException e) {

        }
    }
}
