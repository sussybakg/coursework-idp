package org.coursework.client.network;

import org.coursework.network.protocol.Response;
import tools.jackson.databind.ObjectMapper;

public record ApiResult<T>(boolean success, String message, T data) {
    private static final ObjectMapper JSON = new ObjectMapper();

    public static <T> ApiResult<T> decode(Response response, Class<T> type) {
        if (!response.success()) return new ApiResult<>(false, response.message(), null);
        try {
            T value = JSON.readValue(response.data(), type);
            if (value == null) throw new IllegalArgumentException("Пустой результат");
            return new ApiResult<>(true, response.message(), value);
        } catch (RuntimeException e) {
            return new ApiResult<>(false, "Неожиданный ответ сервера: " + e.getMessage(), null);
        }
    }
}
