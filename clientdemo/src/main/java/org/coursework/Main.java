package org.coursework;

import io.github.cdimascio.dotenv.Dotenv;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

// TODO add repo init
public class Main {
    public static void main(String[] args) {

        Dotenv dotenv = Dotenv.load();
        String address = dotenv.get("SERVER_ADDRESS");
        int port = Integer.parseInt(dotenv.get("SERVER_PORT"));

        try (
                Socket socket = new Socket(address, port);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream())
        ) {
            // LOGIN
            sendRequest(out, in, new Request(
                    1,
                    Operation.LOGIN,
                    "{\"username\":\"admin\", \"password\":\"adminpass\"}"
            ));

            // REGISTER
            sendRequest(out, in, new Request(
                    2,
                    Operation.REGISTER,
                    "{\"username\":\"newuser\", \"password\":\"newuserpass\"}"
            ));

            // LOGOUT
            sendRequest(out, in, new Request(
                    3,
                    Operation.LOGOUT,
                    ""
            ));

            // LOGIN
            sendRequest(out, in, new Request(
                    4,
                    Operation.LOGIN,
                    "{\"username\":\"admin\", \"password\":\"adminpass\"}"
            ));

            // DELETE_USER
            sendRequest(out, in, new Request(
                    5,
                    Operation.DELETE_USER,
                    "{\"username\":\"newuser\"}"
            ));

            // DISCONNECT
            sendRequest(out, in, new Request(
                    6,
                    Operation.DISCONNECT,
                    ""
            ));

        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private static void sendRequest(
            ObjectOutputStream out,
            ObjectInputStream in,
            Request request
    ) throws IOException, ClassNotFoundException {
        out.writeObject(request);
        out.flush();

        Response response = (Response) in.readObject();
        print(response);
    }

    static void print(Response response) {
        System.out.println("Request ID: " + response.getId());
        System.out.println("Success: " + response.isSuccess());
        System.out.println("Message: " + response.getMessage());
        System.out.println("Data: " + response.getData());
        System.out.println("----------------------------");
    }
}