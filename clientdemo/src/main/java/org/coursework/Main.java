package org.coursework;

import io.github.cdimascio.dotenv.Dotenv;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.UnknownHostException;

public class Main {
    public static void main(String[] args) {
        Dotenv dotenv = Dotenv.load();
        String address = dotenv.get("SERVER_ADDRESS");
        int port = Integer.parseInt(dotenv.get("SERVER_PORT"));
        try (Socket socket = new Socket(address, port);
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        ){
            Request registerRequest = new Request(1, Operation.REGISTER, "{\"username\":\"admin\", \"password\":\"adminpass\"}");
            out.writeObject(registerRequest);
            out.flush();
            Response registerResponse = (Response) in.readObject();
            print(registerResponse);

            Request loginRequest = new Request(2, Operation.LOGIN, "{\"username\":\"admin\", \"password\":\"adminpass\"}");
            out.writeObject(loginRequest);
            out.flush();
            Response loginResponse = (Response) in.readObject();
            print(loginResponse);

            Request disconnectRequest = new Request(3, Operation.DISCONNECT, "");
            out.writeObject(disconnectRequest);
            out.flush();
            Response disconnectResponse = (Response) in.readObject();
            print(disconnectResponse);
        } catch (UnknownHostException e) {
            e.printStackTrace();
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    static void print(Response response) {
        System.out.println(response.getId());
        System.out.println(response.getMessage());
        System.out.println(response.getData());
    }
}
