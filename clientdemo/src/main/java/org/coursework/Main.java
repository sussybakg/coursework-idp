
package org.coursework;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

public class Main {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) {

        Dotenv dotenv = Dotenv.load();
        String address = dotenv.get("SERVER_ADDRESS");
        int port = Integer.parseInt(dotenv.get("SERVER_PORT"));

        try (
                Socket socket = new Socket(address, port);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream())
        ) {
            int id = 1;

            // LOGIN
            sendRequest(out, in, new Request(
                    id++,
                    Operation.LOGIN,
                    "{\"username\":\"admin\", \"password\":\"adminpass\"}"
            ));

            // REGISTER
            sendRequest(out, in, new Request(
                    id++,
                    Operation.REGISTER,
                    "{\"username\":\"newuser\", \"password\":\"newuserpass\"}"
            ));

            // LOGOUT
            sendRequest(out, in, new Request(
                    id++,
                    Operation.LOGOUT,
                    ""
            ));

            // LOGIN
            sendRequest(out, in, new Request(
                    id++,
                    Operation.LOGIN,
                    "{\"username\":\"admin\", \"password\":\"adminpass\"}"
            ));

            // DELETE_USER
            sendRequest(out, in, new Request(
                    id++,
                    Operation.DELETE_USER,
                    "{\"username\":\"newuser\"}"
            ));

            // UPLOAD DOCUMENTS
            String storageKey = uploadDocument(
                    out, in, id++, "document.pdf"
            );

            String docxStorageKey = uploadDocument(
                    out, in, id++, "document.docx"
            );

            String txtStorageKey = uploadDocument(
                    out, in, id++, "document.txt"
            );

            // GET_DOCUMENT_LIST
            Response listResponse = sendRequest(out, in, new Request(
                    id++,
                    Operation.GET_DOCUMENT_LIST,
                    ""
            ));

            if (listResponse.isSuccess()) {
                List<DocumentDTO> documents = objectMapper.readValue(
                        (String) listResponse.getData(),
                        new TypeReference<List<DocumentDTO>>() {}
                );

                System.out.println("Documents count: " + documents.size());
                documents.forEach(System.out::println);
            }

            // GET_DOCUMENT_LIST
            Response duplicateResponse = sendRequest(out, in, new Request(
                    id++,
                    Operation.FIND_DUPLICATES,
                    ""
            ));

            if (duplicateResponse.isSuccess()) {
                List<DocumentDTO> duplicates = objectMapper.readValue(
                        (String) duplicateResponse.getData(),
                        new TypeReference<List<DocumentDTO>>() {}
                );

                System.out.println("Duplicates count: " + duplicates.size());
                duplicates.forEach(System.out::println);
            }

            // DOWNLOAD_DOCUMENT
            Response downloadResponse = sendRequest(out, in, new Request(
                    id++,
                    Operation.DOWNLOAD_DOCUMENT,
                    docxStorageKey
            ));

            if (downloadResponse.isSuccess()) {
                DocumentDTO document = objectMapper.readValue(
                        (String) downloadResponse.getData(),
                        DocumentDTO.class
                );

                byte[] payload = downloadResponse.getPayload();

                System.out.println("Downloaded document: " + document);
                System.out.println("Downloaded bytes: " + payload.length);
            }

            // DELETE_DOCUMENT
            sendRequest(out, in, new Request(
                    id++,
                    Operation.DELETE_DOCUMENT,
                    storageKey
            ));

            sendRequest(out, in, new Request(
                    id++,
                    Operation.DELETE_DOCUMENT,
                    docxStorageKey
            ));

            sendRequest(out, in, new Request(
                    id++,
                    Operation.DELETE_DOCUMENT,
                    txtStorageKey
            ));

            // DISCONNECT
            sendRequest(out, in, new Request(
                    id,
                    Operation.DISCONNECT,
                    ""
            ));

        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    private static String uploadDocument(
            ObjectOutputStream out,
            ObjectInputStream in,
            int id,
            String filename
    ) throws IOException, ClassNotFoundException {

        Path path = Path.of(
                System.getProperty("user.dir"),
                "..",
                "clientdemo",
                filename
        ).normalize();

        System.out.println("File: " + path.toAbsolutePath());

        byte[] file = Files.readAllBytes(path);

        String sha256;
        try {
            sha256 = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(file)
            );
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }

        Response response = sendRequest(out, in, new Request(
                id,
                Operation.UPLOAD_DOCUMENT,
                "{\"filename\":\"" + filename + "\", \"sha256\":\"" + sha256 + "\"}",
                file
        ));

        if (!response.isSuccess() || response.getData() == null) {
            throw new IllegalStateException(
                    "Не удалось загрузить документ: " + filename
            );
        }

        String storageKey = response.getData();

        System.out.println("Storage key: " + storageKey);

        return storageKey;
    }

    private static Response sendRequest(
            ObjectOutputStream out,
            ObjectInputStream in,
            Request request
    ) throws IOException, ClassNotFoundException {

        out.writeObject(request);
        out.flush();

        Response response = (Response) in.readObject();
        print(response);

        return response;
    }

    static void print(Response response) {
        System.out.println("----------------------------");
        System.out.println("Request ID: " + response.getId());
        System.out.println("Success: " + response.isSuccess());
        System.out.println("Message: " + response.getMessage());
        System.out.println("Data: " + response.getData());
    }
}
