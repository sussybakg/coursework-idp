package org.coursework.client.report;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.coursework.client.network.Connection;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;
import org.junit.jupiter.api.Test;

class RemoteReportApiTest {
    private final Connection connection = mock(Connection.class);
    private final ReportApi api = new RemoteReportApi(connection);

    @Test
    void readsReportsWithLegacyDefaults() {
        when(connection.send(Operation.GET_REPORT_LIST, ""))
                .thenReturn(new Response(1, true, "", "[{\"id\":12,\"sourceFilename\":\"doc\"}]"));

        assertEquals(List.of(new ReportInfo(12, "Отчёт", "doc", "", "READY", "pdf")), api.listReports());
    }

    @Test
    void exportsFileAndRejectsMissingPayload() {
        byte[] content = {1, 2, 3};
        when(connection.send(Operation.DOWNLOAD_REPORT, "{\"id\":12}"))
                .thenReturn(new Response(1, true, "", null, content), new Response(2, true, "", null));

        var exported = api.exportReport(12);
        assertTrue(exported.success());
        assertArrayEquals(content, exported.content());
        assertFalse(api.exportReport(12).success());
    }
}
