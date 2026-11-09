package org.coursework.document.mapper;

import org.coursework.document.dto.DocumentDTO;
import org.coursework.document.dto.DocumentMetadata;
import org.coursework.document.entity.Document;
import org.coursework.document.enums.DocumentFormat;
import org.coursework.document.processing.analysis.Classification;
import org.coursework.document.processing.analysis.ExtractedField;
import org.coursework.exception.BadRequestException;
import org.coursework.exception.FormatNotSetException;
import org.coursework.network.protocol.Request;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

public class DocumentMapper {
    private final ObjectMapper mapper;
    public DocumentMapper() {
        this.mapper = new ObjectMapper();
    }

    public DocumentMetadata readMetadata(Request request) {
        try{
            String filename = mapper.readTree(request.getData()).get("filename").asString();
            String sha256 = mapper.readTree(request.getData()).get("sha256").asString();
            Optional<DocumentFormat> format = DocumentFormat.fromFilename(filename);
            if(format.isEmpty()) throw new FormatNotSetException("Не указано расширение файла");
            return new DocumentMetadata(filename, sha256, format.get());
        } catch (JacksonException | NullPointerException e){
            throw new BadRequestException("Не удалось извлечь значения полей запроса", e);
        }
    }


    public String readStorageKey(Request request) {
        try{
            String data = request.getData();
            if (data == null || data.isBlank()) {
                throw new BadRequestException("Не указан ключ хранилища");
            }

            return mapper.readTree(data).get("storageKey").asString();
        } catch (Exception e){
            throw new BadRequestException("Не удалось прочитать ключ хранилища", e);
        }
    }

    public boolean readOcrRequired(Request request) {
        try{
            String data = request.getData();
            if (data == null || data.isBlank()) {
                throw new BadRequestException("Не указан ключ хранилища");
            }

            return mapper.readTree(data).get("ocrRequired").asBoolean();
        } catch (Exception e){
            throw new BadRequestException("Не удалось прочитать флаг необходимости OCR", e);
        }
    }

    public DocumentDTO toDto(Document document) {
        return new DocumentDTO(
                document.getOriginalFilename(),
                document.getFormat(),
                document.getSizeBytes(),
                document.getSha256(),
                document.getStorageKey());
    }

    public String dtoToJson(DocumentDTO documentDTO) {
        try {
            return mapper.writeValueAsString(documentDTO);
        } catch (JacksonException | NullPointerException e){
            throw new BadRequestException("Не удалось записать данные о документе", e);
        }
    }

    public String documentsToJson(List<DocumentDTO> documents) {
        try {
            return mapper.writeValueAsString(documents);
        } catch (JacksonException | NullPointerException e){
            throw new BadRequestException("Не удалось преобразовать список документов", e);
        }
    }

    public String fieldsToJson(List<ExtractedField> fields) {
        try {
            return mapper.writeValueAsString(fields);
        } catch (JacksonException | NullPointerException e){
            throw new BadRequestException("Не удалось преобразовать список документов", e);
        }
    }

    public String classificationToJson(Classification classifications) {
        try {
            return mapper.writeValueAsString(classifications);
        } catch (JacksonException | NullPointerException e){
            throw new BadRequestException("Не удалось преобразовать список документов", e);
        }
    }

}
