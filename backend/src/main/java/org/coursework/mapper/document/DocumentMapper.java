package org.coursework.mapper.document;

import java.util.List;
import java.util.Optional;
import lombok.NonNull;
import org.coursework.exception.document.FormatNotSetException;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.analysis.DocumentSummaryDTO;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.document.DocumentMetadata;
import org.coursework.model.dto.document.DocumentStatusDTO;
import org.coursework.model.dto.request.StorageKeyDTO;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.network.protocol.Request;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.ExtractedField;
import tools.jackson.databind.JsonNode;

public class DocumentMapper {
	private static final int DEFAULT_MAX_SENTENCES = 10;

	private final JsonSupport json;

	public DocumentMapper(@NonNull JsonSupport json) {
		this.json = json;
	}

	public DocumentMetadata readMetadata(Request request) {
		JsonNode body = json.readObject(request);
		String filename = json.requireString(body, "filename");
		String sha256 = json.requireString(body, "sha256");
		Optional<DocumentFormat> format = DocumentFormat.fromFilename(filename);
		if (format.isEmpty())
			throw new FormatNotSetException("Не указано расширение файла");
		return new DocumentMetadata(filename, sha256, format.get());
	}

	public String readStorageKey(Request request) {
		return json.requireString(json.readObject(request), "storageKey");
	}

	public boolean readOcrRequired(Request request) {
		return json.requireBoolean(json.readObject(request), "ocrRequired");
	}

	public boolean readRefreshText(Request request) {
		JsonNode body = json.readObject(request);
		return body.has("refreshText") && json.requireBoolean(body, "refreshText");
	}

	public int readMaxSentences(Request request) {
		try {
			JsonNode node = json.readObject(request).get("maxSentences");
			return node != null ? Math.max(1, Math.min(50, node.asInt(DEFAULT_MAX_SENTENCES))) : DEFAULT_MAX_SENTENCES;
		} catch (RuntimeException e) {
			return DEFAULT_MAX_SENTENCES;
		}
	}

	public DocumentDTO toDto(Document document) {
		return new DocumentDTO(document.getOriginalFilename(), document.getFormat(), document.getSizeBytes(), document.getSha256(), document
		    .getStorageKey(), document.getStatus(), document.getUploadedAt().toString(), document.getDocTypeEntity().getTitle());
	}

	public String documentToJson(DocumentDTO documentDTO) {
		return json.write(documentDTO);
	}

	public String documentsToJson(List<DocumentDTO> documents) {
		return json.write(documents);
	}

	public String textToJson(DocumentTextDTO dto) {
		return json.write(dto);
	}

	public String storageKeyToJson(String key) {
		return json.write(new StorageKeyDTO(key));
	}

	public String classificationToJson(Classification classification) {
		return json.write(classification);
	}

	public String fieldsToJson(List<ExtractedField> fields) {
		return json.write(fields);
	}

	public String summaryToJson(DocumentSummaryDTO summary) {
		return json.write(summary);
	}

	public String statusToJson(DocumentStatusDTO status) {
		return json.write(status);
	}
}
