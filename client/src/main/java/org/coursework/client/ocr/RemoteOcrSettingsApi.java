package org.coursework.client.ocr;

import org.coursework.client.network.Connection;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public final class RemoteOcrSettingsApi {
    public record Result(OcrSettings settings, String error) {}

    private final Connection connection;
    private final ObjectMapper json = new ObjectMapper();

    public RemoteOcrSettingsApi(Connection connection) {
        this.connection = connection;
    }

    public Result load() {
        return parse(connection.send(Operation.GET_OCR_SETTINGS, null));
    }

    public Result save(OcrSettings settings) {
        return parse(connection.send(Operation.UPDATE_OCR_SETTINGS, json.writeValueAsString(settings)));
    }

    private Result parse(Response response) {
        if (!response.success()) return new Result(null, response.message());
        if (response.data() != null) {
            try {
                OcrSettings settings = json.readValue(response.data(), OcrSettings.class);
                if (settings != null) return new Result(settings, null);
            } catch (JacksonException e) {
                return new Result(null, "Сервер вернул параметры OCR в неверном формате.");
            }
        }
        return new Result(null, "Сервер не вернул параметры OCR.");
    }
}
