package org.coursework.network.action.document;

import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;

@Log4j2
public class GetDocumentStatusAction implements Action {
    private final DocumentService service;
    private final DocumentMapper mapper;

    public GetDocumentStatusAction(DocumentService service, DocumentMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        String key = mapper.readStorageKey(request);
        DocumentStatus status = service.getDocumentStatus(key, context.principal());
        log.info("Успешное получение статуса документа storageKey = {}", key);
        return new DispatchResult(new Response(request.getId(),
                true,
                "Успешное получение статуса документа",
                mapper.statusToJson(status)),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.BASIC_ANALYSIS;
    }
}
