package org.coursework.client.document;

import org.coursework.model.dto.document.DocumentStatusDTO;
import tools.jackson.databind.ObjectMapper;

public record DocumentStatus(String state, boolean ocrReady) {
    public static DocumentStatus parse(String json) {
        var dto = new ObjectMapper().readValue(json, DocumentStatusDTO.class);
        if (dto == null || dto.status() == null) throw new IllegalArgumentException("Не указан статус документа");
        return new DocumentStatus(dto.status().name(), dto.ocrReady());
    }

    public boolean isProcessing() { return "PROCESSING".equals(state); }
}
