package org.coursework.client.audit;

import java.util.List;
import org.coursework.client.network.Connection;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public final class RemoteAuditApi {
    public record Result(List<org.coursework.model.dto.audit.AuditLogDTO> entries, String error) {}

    private final Connection connection;
    private final ObjectMapper json = new ObjectMapper();

    public RemoteAuditApi(Connection connection) {
        this.connection = connection;
    }

    public Result recent() {
        Response response = connection.send(Operation.GET_AUDIT_LOG, null);
        if (!response.success()) return new Result(List.of(), response.message());
        if (response.data() == null) return new Result(List.of(), "Сервер не вернул журнал аудита");
        try {
            List<org.coursework.model.dto.audit.AuditLogDTO> entries = json.readerForListOf(org.coursework.model.dto.audit.AuditLogDTO.class).readValue(response.data());
            return new Result(List.copyOf(entries), null);
        } catch (JacksonException | NullPointerException e) {
            return new Result(List.of(), "Неожиданный формат журнала аудита");
        }
    }
}
