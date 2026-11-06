package org.coursework.client.network;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Одно TCP-соединение с сервером. Подключается при первом запросе и переподключается
 * при следующем, если связь оборвалась. Запросы выполняются строго по одному.
 */
public class SocketConnection implements Connection {
    /** id ответа, которым сервер сообщает об ошибке до разбора запроса; после него он закрывает соединение. */
    private static final long SERVER_ERROR_ID = -1;

    private final String host;
    private final int port;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    private long lastRequestId = 0;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public SocketConnection(String host, int port, int connectTimeoutMs, int readTimeoutMs) {
        this.host = host;
        this.port = port;
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
    }

    @Override
    public synchronized Response send(Operation operation, String data, byte[] payload) {
        try {
            ensureConnected();
            Request request = new Request(++lastRequestId, operation, data, payload);
            out.writeObject(request);
            out.flush();
            out.reset();                              // иначе поток держит в памяти все отправленные файлы

            Response response = (Response) in.readObject();
            if (response.getId() == SERVER_ERROR_ID) {
                closeQuietly();                       // сервер закрывает соединение после такого ответа
            } else if (response.getId() != request.getId()) {
                throw new IOException("Ответ сервера не соответствует запросу");
            }
            return response;
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            closeQuietly();
            throw new ConnectionException("Нет связи с сервером (" + host + ":" + port + ")", e);
        }
    }

    @Override
    public synchronized boolean isConnected() {
        return socket != null && !socket.isClosed();
    }

    @Override
    public synchronized void close() {
        closeQuietly();
    }

    private void ensureConnected() throws IOException {
        if (isConnected()) return;
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), connectTimeoutMs);
            s.setSoTimeout(readTimeoutMs);
            // порядок потоков зеркален серверу: он сначала создаёт Input, затем Output
            out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            in = new ObjectInputStream(s.getInputStream());
            socket = s;
        } catch (IOException e) {
            try { s.close(); } catch (IOException ignored) { }
            throw e;
        }
    }

    private void closeQuietly() {
        if (socket != null) {
            try { socket.close(); } catch (IOException ignored) { }
        }
        socket = null;
        out = null;
        in = null;
    }
}
