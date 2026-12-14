package org.coursework.client.document;

import org.coursework.client.network.Connection;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RemoteWorkflowTest {
    @Test void obeysServerLimitBeforeSendingFile(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        var file = java.nio.file.Files.write(dir.resolve("sample.txt"), new byte[]{1,2,3});
        var connection = mock(Connection.class);
        var api = new RemoteDocumentApi(connection);
        when(connection.send(Operation.GET_UPLOAD_LIMIT, null))
                .thenReturn(new Response(1,true,"ok","{\"maxFileBytes\":2}"),
                        new Response(2,true,"ok","{\"maxFileBytes\":3}"));
        assertFalse(api.upload(file).success());
        verify(connection, never()).send(eq(Operation.UPLOAD_DOCUMENT), anyString(), any());
        when(connection.send(eq(Operation.UPLOAD_DOCUMENT), anyString(), any(byte[].class)))
                .thenReturn(new Response(3,true,"ok","{\"storageKey\":\"key\"}"));
        assertTrue(api.upload(file).success());
        verify(connection, times(2)).send(Operation.GET_UPLOAD_LIMIT, null);
        verify(connection).send(eq(Operation.UPLOAD_DOCUMENT), anyString(), any(byte[].class));
    }

    @Test void sendsSingleAnalysisRequest() {
        var connection = mock(Connection.class);
        var api = new RemoteDocumentApi(connection);
        when(connection.send(eq(Operation.ANALYZE_DOCUMENT), anyString()))
                .thenReturn(new Response(1, true, "ok", "{}"));
        assertTrue(api.analyze("key", false).success());
        verify(connection).send(eq(Operation.ANALYZE_DOCUMENT), contains("storageKey"));
        verifyNoMoreInteractions(connection);
    }

    @Test void propagatesDeniedAccess() {
        var connection = mock(Connection.class);
        var api = new RemoteDocumentApi(connection);
        when(connection.send(any(), anyString())).thenReturn(new Response(1, false, "Нет доступа", null));
        assertFalse(api.prepare("key", true, true).success());
        assertFalse(api.validate("key", false).success());
        assertFalse(api.statistics().success());
        verify(connection).send(eq(Operation.PREPARE_TEXT), contains("refreshText"));
        verify(connection).send(eq(Operation.VALIDATE_FIELDS), contains("ocrRequired"));
        verify(connection).send(Operation.GET_DOCUMENT_STATISTICS, "");
    }
}
