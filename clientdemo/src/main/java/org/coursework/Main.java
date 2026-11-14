package org.coursework;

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
import java.util.LinkedHashMap;
import java.util.Map;

public class Main {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final Map<String, String> TEST_DOCUMENTS = new LinkedHashMap<>();

    static {
//        TEST_DOCUMENTS.put("sample_01.docx", "CONTRACT");
//        TEST_DOCUMENTS.put("sample_02.pdf", "INVOICE");
//        TEST_DOCUMENTS.put("sample_03.docx", "ACT");
//        TEST_DOCUMENTS.put("sample_04.pdf", "WAYBILL");
//        TEST_DOCUMENTS.put("sample_05.docx", "UNKNOWN");
//        TEST_DOCUMENTS.put("sample_06.pdf", "CONTRACT");
//        TEST_DOCUMENTS.put("sample_07.docx", "INVOICE");
//        TEST_DOCUMENTS.put("sample_08.pdf", "ACT");
//        TEST_DOCUMENTS.put("sample_09.docx", "WAYBILL");
//        TEST_DOCUMENTS.put("sample_10.pdf", "UNKNOWN");

        TEST_DOCUMENTS.put("sample_02_ocr.pdf", "UNKNOWN");
        TEST_DOCUMENTS.put("ocrTest.pdf", "UNKNOWN");
    }

    public static void main(String[] args) {
        Dotenv dotenv = Dotenv.load();

        String address = dotenv.get("SERVER_ADDRESS");
        int port = Integer.parseInt(dotenv.get("SERVER_PORT"));

        Path documentsDirectory = Path.of(
                System.getProperty("user.dir"),
                "..",
                "clientdemo",
                "idp_classification_test"
        ).normalize();

        Map<String, String> results = new LinkedHashMap<>();

        try (
                Socket socket = new Socket(address, port);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream())
        ) {
            int id = 1;

            // LOGIN
            Response loginResponse = sendRequest(out, in, new Request(
                    id++,
                    Operation.LOGIN,
                    "{\"username\":\"admin\", \"password\":\"adminpass\"}"
            ));

            if (!loginResponse.isSuccess()) {
                throw new IllegalStateException("Не удалось авторизоваться");
            }

            // UPLOAD, CLASSIFY AND EXTRACT VALUES
            for (Map.Entry<String, String> entry : TEST_DOCUMENTS.entrySet()) {
                String filename = entry.getKey();
                String expectedClass = entry.getValue();

                boolean ocrRequired = filename.contains(".pdf");

                System.out.println("\n================================");
                System.out.println("Документ: " + filename);
                System.out.println("Эталонный класс: " + expectedClass);
                System.out.println("OCR required: " + ocrRequired);
                System.out.println("================================");

                String storageKey = uploadDocument(
                        out, in, id++, documentsDirectory, filename, ocrRequired
                );

                String documentData = objectMapper.writeValueAsString(
                        Map.of(
                                "storageKey", storageKey,
                                "ocrRequired", ocrRequired
                        )
                );
                System.out.println(documentData);
                // CLASSIFY
                Response classificationResponse = sendRequest(
                        out,
                        in,
                        new Request(
                                id++,
                                Operation.CLASSIFY,
                                documentData
                        )
                );

                if (classificationResponse.isSuccess()) {
                    String actualClass = String.valueOf(
                            classificationResponse.getData()
                    );

                    results.put(filename, actualClass);

                    System.out.println("Эталон: " + expectedClass);
                    System.out.println("Результат: " + actualClass);
                    System.out.println(
                            "Совпадение: " + expectedClass.equalsIgnoreCase(actualClass)
                    );
                } else {
                    results.put(filename, "CLASSIFICATION_ERROR");
                    System.out.println("Ошибка классификации: "
                            + classificationResponse.getMessage());
                }

                // EXTRACT_VALUES
                Response extractResponse = sendRequest(
                        out,
                        in,
                        new Request(
                                id++,
                                Operation.EXTRACT_VALUES,
                                documentData
                        )
                );

                if (extractResponse.isSuccess()) {
                    System.out.println("Извлеченные поля:");
                    System.out.println(String.valueOf(extractResponse.getData()));
                } else {
                    System.out.println("Ошибка извлечения полей: "
                            + extractResponse.getMessage());
                }

                // SUMMARIZE
                String summarizeData = objectMapper.writeValueAsString(
                        Map.of(
                                "storageKey", storageKey,
                                "ocrRequired", ocrRequired,
                                "maxSentences", 5
                        )
                );
                Response summarizeResponse = sendRequest(
                        out,
                        in,
                        new Request(
                                id++,
                                Operation.SUMMARIZE,
                                summarizeData
                        )
                );

                if (summarizeResponse.isSuccess()) {
                    System.out.println("Суммаризация:");
                    System.out.println(String.valueOf(summarizeResponse.getData()));
                } else {
                    System.out.println("Ошибка суммаризации: "
                            + summarizeResponse.getMessage());
                }
            }

            // SUMMARY
            System.out.println("\n\n========== SUMMARY ==========");

            int correct = 0;

            for (Map.Entry<String, String> entry : TEST_DOCUMENTS.entrySet()) {
                String filename = entry.getKey();
                String expected = entry.getValue();
                String actual = results.getOrDefault(filename, "NOT_PROCESSED");

                boolean matches = expected.equalsIgnoreCase(actual);

                if (matches) {
                    correct++;
                }

                System.out.printf(
                        "%-20s | Expected: %-10s | Actual: %-20s | %s%n",
                        filename,
                        expected,
                        actual,
                        matches ? "OK" : "FAIL"
                );
            }

            System.out.println("------------------------------");
            System.out.println("Correct: " + correct + "/" + TEST_DOCUMENTS.size());
            System.out.printf(
                    "Accuracy: %.2f%%%n",
                    correct * 100.0 / TEST_DOCUMENTS.size()
            );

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
            Path directory,
            String filename,
            boolean ocrRequired
    ) throws IOException, ClassNotFoundException {

        Path path = directory.resolve(filename);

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

        String uploadData = objectMapper.writeValueAsString(
                Map.of(
                        "filename", filename,
                        "sha256", sha256,
                        "ocrRequired", ocrRequired
                )
        );

        Response response = sendRequest(out, in, new Request(
                id,
                Operation.UPLOAD_DOCUMENT,
                uploadData,
                file
        ));

        if (!response.isSuccess() || response.getData() == null) {
            throw new IllegalStateException(
                    "Не удалось загрузить документ: " + filename
            );
        }

        String storageKey = extractStorageKey(response.getData());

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

    private static void print(Response response) {
        System.out.println("----------------------------");
        System.out.println("Request ID: " + response.getId());
        System.out.println("Success: " + response.isSuccess());
        System.out.println("Message: " + response.getMessage());
        System.out.println("Data: " + response.getData());
    }

    private static String extractStorageKey(String json) {
        try {
            return objectMapper.readTree(json).get("storageKey").asText();
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось извлечь storageKey из ответа: " + json, e);
        }
    }
}