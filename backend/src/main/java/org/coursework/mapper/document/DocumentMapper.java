package org.coursework.mapper.document;

import java.util.List;
import java.util.Optional;
import org.coursework.exception.BadRequestException;
import org.coursework.exception.FormatNotSetException;
import org.coursework.model.dto.document.*;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.network.protocol.Request;
import org.coursework.processing.analysis.Classification;
import org.coursework.processing.analysis.ExtractedField;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public class DocumentMapper {
	private final ObjectMapper mapper;

	public DocumentMapper() {
		this.mapper = new ObjectMapper();
	}

	public DocumentMetadata readMetadata(Request request) {
		try {
			String filename = mapper.readTree(request.getData()).get("filename").asString();
			String sha256 = mapper.readTree(request.getData()).get("sha256").asString();
			Optional<DocumentFormat> format = DocumentFormat.fromFilename(filename);
			if (format.isEmpty())
				throw new FormatNotSetException("Не указано расширение файла");
			return new DocumentMetadata(filename, sha256, format.get());
		} catch (JacksonException | NullPointerException e) {
			throw new BadRequestException("Не удалось извлечь значения полей запроса", e);
		}
	}

	public String readStorageKey(Request request) {
		try {
			String data = request.getData();
			if (data == null || data.isBlank()) {
				throw new BadRequestException("Не указан ключ хранилища");
			}

			return mapper.readTree(data).get("storageKey").asString();
		} catch (Exception e) {
			throw new BadRequestException("Не удалось прочитать ключ хранилища", e);
		}
	}

	public boolean readOcrRequired(Request request) {
		try {
			String data = request.getData();
			if (data == null || data.isBlank()) {
				throw new BadRequestException("Не указан ключ хранилища");
			}

			return mapper.readTree(data).get("ocrRequired").asBoolean();
		} catch (Exception e) {
			throw new BadRequestException("Не удалось прочитать флаг необходимости OCR", e);
		}
	}

	public int readMaxSentences(Request request) {
		try {
			String data = request.getData();
			if (data == null || data.isBlank()) {
				return 5; // default
			}
			var node = mapper.readTree(data).get("maxSentences");
			return node != null ? node.asInt(5) : 5;
		} catch (Exception e) {
			return 5; // default on error
		}
	}

	public DocumentDTO toDto(Document document) {
		return new DocumentDTO(document.getOriginalFilename(), document.getFormat(), document.getSizeBytes(), document.getSha256(), document.getStorageKey(), document.getStatus());
	}

	public String documentToJson(DocumentDTO documentDTO) {
		return write(documentDTO);
	}

    public String textToJson(DocumentTextDTO dto)  {
        return write(dto);
    }

    public String storageKeyToJson(String key) {
        return write(new StorageKeyDTO(key));
    }

	public String classificationToJson(Classification classifications) {
		return write(classifications);
	}

    public String documentsToJson(List<DocumentDTO> documents) {
        return write(documents);
    }

    public String fieldsToJson(List<ExtractedField> fields) {
        return write(fields);
    }

    public String summaryToJson(DocumentSummaryDTO summary) {
        return write(summary);
    }

    public String statusToJson(DocumentStatus status) {
        return write(new DocumentStatusDTO(status));
    }

    private String write(Object object){
        try {
            return mapper.writeValueAsString(object);
        } catch (JacksonException | NullPointerException e) {
            throw new BadRequestException("Не удалось преобразовать данные в json", e);
        }
    }
}
