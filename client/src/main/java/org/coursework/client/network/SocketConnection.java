package org.coursework.client.network;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class SocketConnection implements Connection {
    private static final long SERVER_ERROR_ID = -1;
    private static final int CONNECT_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 700;

    private final String host;
    private final int port;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    private long lastRequestId = 0;
    private volatile Socket socket;
    private volatile boolean aborted;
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
            out.reset();

            Response response = (Response) in.readObject();
            if (response.id() == SERVER_ERROR_ID) {
                closeQuietly();
                throw new ConnectionException(response.message(), null);
            }
            if (response.id() != request.id()) {
                throw new IOException("Ответ сервера не соответствует запросу");
            }
            return response;
        } catch (SocketTimeoutException e) {
            closeQuietly();
            throw new ConnectionException("Сервер не ответил вовремя", e);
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
        if (aborted || Thread.currentThread().isInterrupted()) throw new IOException("Соединение закрыто");
        if (isConnected()) return;
        IOException last = null;
        for (int attempt = 1; attempt <= CONNECT_ATTEMPTS; attempt++) {
            if (aborted || Thread.currentThread().isInterrupted()) throw new IOException("Соединение закрыто");
            try {
                connectOnce();
                return;
            } catch (IOException e) {
                last = e;
                if (attempt < CONNECT_ATTEMPTS) pause(RETRY_DELAY_MS * attempt);
            }
        }
        throw last;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void connectOnce() throws IOException {
        Socket s = new Socket();
        socket = s;
        try {
            if (aborted || Thread.currentThread().isInterrupted()) throw new IOException("Соединение закрыто");
            s.connect(new InetSocketAddress(host, port), connectTimeoutMs);
            s.setSoTimeout(readTimeoutMs);

            out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            in = new ObjectInputStream(s.getInputStream());
            in.setObjectInputFilter(org.coursework.network.protocol.ProtocolFilter.responses());
            socket = s;
        } catch (IOException e) {
            try { s.close(); } catch (IOException ignored) { }
            throw e;
        }
    }

    @Override
    public void abort() {
        aborted = true;
        Socket active = socket;
        if (active != null) try { active.close(); } catch (IOException ignored) {}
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
