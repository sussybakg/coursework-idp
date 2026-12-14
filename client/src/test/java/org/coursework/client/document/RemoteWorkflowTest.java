package org.coursework.client.document;

import org.coursework.client.network.Connection;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RemoteWorkflowTest {
    @Test void sendsFileWithoutClientLimit(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        var file = java.nio.file.Files.write(dir.resolve("sample.txt"), new byte[]{1,2,3});
        var connection = mock(Connection.class);
        var api = new RemoteDocumentApi(connection);
        when(connection.send(eq(Operation.UPLOAD_DOCUMENT), anyString(), any(byte[].class)))
                .thenReturn(new Response(1,false,"Server limit",null));
        assertFalse(api.upload(file).success());
        verify(connection).send(eq(Operation.UPLOAD_DOCUMENT), anyString(), any(byte[].class));
        verifyNoMoreInteractions(connection);
    }

    @Test void sendsSingleAnalysisRequest() {
        var connection = mock(Connection.class);
        var api = new RemoteDocumentApi(connection);
        when(connection.send(eq(Operation.ANALYZE_DOCUMENT), anyString()))
                .thenReturn(new Response(1, true, "ok", "{\"text\":\"example\",\"classification\":{\"type\":\"UNKNOWN\",\"confidence\":0},\"fields\":[],\"summary\":\"example\"}"));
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
