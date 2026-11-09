package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.document.mapper.DocumentMapper;
import org.coursework.document.processing.analysis.ExtractedField;
import org.coursework.document.service.DocumentService;
import org.coursework.document.validator.MetadataValidator;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.enums.Permission;

import java.util.List;

@Log4j2
public class ExtractFieldsAction extends DocumentAction {
    public ExtractFieldsAction(DocumentService service, DocumentMapper mapper, MetadataValidator validator) {
        super(service, mapper, validator);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        String storageKey = mapper.readStorageKey(request);
        boolean ocrRequired = mapper.readOcrRequired(request);
        List<ExtractedField> extractedFields = service.extractFields(storageKey, ocrRequired);
        log.info("Успешное извлечение полей документа storageKey = {}", storageKey);
        return new DispatchResult(new Response(request.getId(),
                true,
                "Успешное извлечение полей",
                mapper.fieldsToJson(extractedFields)),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.ADVANCED_ANALYSIS;
    }
}
