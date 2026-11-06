package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.document.dto.DocumentContent;
import org.coursework.document.service.DocumentService;
import org.coursework.document.mapper.DocumentMapper;
import org.coursework.document.validator.MetadataValidator;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.enums.Permission;

@Log4j2
public class FindDocumentByStorageKeyAction extends DocumentAction {
    public FindDocumentByStorageKeyAction(DocumentService service, DocumentMapper mapper, MetadataValidator validator) {
        super(service, mapper, validator);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        String storageKey = mapper.readStorageKey(request);
        DocumentContent documentContent = service.findByStorageKeyWithContent(storageKey);
        String data = mapper.dtoToJson(mapper.toDto(documentContent.document()));
        log.info("Найден документ с storageKey = {}", documentContent.document().getStorageKey());
        return new DispatchResult(new Response(request.getId(),
                true,
                "Найден документ с storageKey = " + storageKey,
                data,
                documentContent.content()),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.DOCUMENT_READ;
    }
}
