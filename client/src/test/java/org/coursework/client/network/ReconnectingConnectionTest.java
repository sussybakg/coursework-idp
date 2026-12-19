package org.coursework.client.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.junit.jupiter.api.Test;

class ReconnectingConnectionTest {
    private static final String CREDENTIALS = "credentials";
    private static final Response OK = new Response(1, true, "ok", null);

    @Test
    void serverTimeoutRestoresSessionBeforeRetryingRead() throws Exception {
        var executor = Executors.newSingleThreadExecutor();
        try (var server = new ServerSocket(0, 2, InetAddress.getLoopbackAddress());
             var connection = new ReconnectingConnection(new SocketConnection(
                     server.getInetAddress().getHostAddress(), server.getLocalPort(), 2_000, 2_000))) {
            server.setSoTimeout(4_000);
            var requests = executor.submit(() -> {
                try (Socket socket = server.accept();
                     var input = new ObjectInputStream(socket.getInputStream());
                     var output = new ObjectOutputStream(socket.getOutputStream())) {
                    socket.setSoTimeout(4_000);
                    replyOk(input, output, Operation.LOGIN);
                    assertEquals(Operation.GET_USER_LIST, ((Request) input.readObject()).operation());
                    output.writeObject(new Response(-1, false, "Превышено время ожидания", null));
                    output.flush();
                }
                try (Socket socket = server.accept();
                     var input = new ObjectInputStream(socket.getInputStream());
                     var output = new ObjectOutputStream(socket.getOutputStream())) {
                    socket.setSoTimeout(4_000);
                    replyOk(input, output, Operation.LOGIN);
                    replyOk(input, output, Operation.GET_USER_LIST);
                }
                return null;
            });

            assertTrue(connection.send(Operation.LOGIN, CREDENTIALS).success());
            assertTrue(connection.send(Operation.GET_USER_LIST, null).success());
            requests.get(5, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void restoresSessionWithoutRepeatingWrite() {
        Connection delegate = mock(Connection.class);
        var connection = new ReconnectingConnection(delegate);
        when(delegate.send(Operation.LOGIN, CREDENTIALS, null)).thenReturn(OK);
        when(delegate.send(Operation.UPLOAD_DOCUMENT, "file", null))
                .thenThrow(new ConnectionException("Timeout", null));

        connection.send(Operation.LOGIN, CREDENTIALS);
        assertThrows(SessionRestoredException.class, () -> connection.send(Operation.UPLOAD_DOCUMENT, "file"));

        var calls = inOrder(delegate);
        calls.verify(delegate).send(Operation.LOGIN, CREDENTIALS, null);
        calls.verify(delegate).send(Operation.UPLOAD_DOCUMENT, "file", null);
        calls.verify(delegate).send(Operation.LOGIN, CREDENTIALS, null);
        calls.verifyNoMoreInteractions();
    }

    @Test
    void closesAnonymousConnectionIfLoginCannotBeRestored() {
        Connection delegate = mock(Connection.class);
        var connection = new ReconnectingConnection(delegate);
        when(delegate.send(Operation.LOGIN, CREDENTIALS, null))
                .thenReturn(OK, new Response(2, false, "Invalid login", null));
        when(delegate.send(Operation.GET_USER_LIST, null, null))
                .thenThrow(new ConnectionException("Timeout", null));

        assertTrue(connection.send(Operation.LOGIN, CREDENTIALS).success());
        assertThrows(ConnectionException.class, () -> connection.send(Operation.GET_USER_LIST, null));
        verify(delegate).close();
        assertFalse(connection.isConnected());
    }

    @Test
    void requestsNewLoginIfPermissionsChangedDuringReconnect() {
        Connection delegate = mock(Connection.class);
        var connection = new ReconnectingConnection(delegate);
        when(delegate.send(Operation.LOGIN, CREDENTIALS, null))
                .thenReturn(new Response(1, true, "ok", "{\"permissions\":[\"USER_MANAGE\"]}"),
                        new Response(2, true, "ok", "{\"permissions\":[]}"));
        when(delegate.send(Operation.GET_USER_LIST, null, null))
                .thenThrow(new ConnectionException("Timeout", null));

        assertTrue(connection.send(Operation.LOGIN, CREDENTIALS).success());
        var error = assertThrows(ConnectionException.class, () -> connection.send(Operation.GET_USER_LIST, null));

        assertEquals("Права доступа изменились", error.getMessage());
        verify(delegate).send(Operation.GET_USER_LIST, null, null);
        verify(delegate).close();
    }

    private static void replyOk(ObjectInputStream input, ObjectOutputStream output,
                                Operation operation) throws Exception {
        Request request = (Request) input.readObject();
        assertEquals(operation, request.operation());
        output.writeObject(new Response(request.id(), true, "ok", null));
        output.flush();
    }
}
