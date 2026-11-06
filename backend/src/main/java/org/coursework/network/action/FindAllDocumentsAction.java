package org.coursework.network.action;

import org.coursework.document.mapper.DocumentMapper;
import org.coursework.document.service.DocumentService;
import org.coursework.document.validator.MetadataValidator;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.user.enums.Permission;

public class FindAllDocumentsAction extends DocumentAction {
    public FindAllDocumentsAction(DocumentService service, DocumentMapper mapper, MetadataValidator validator) {
        super(service, mapper, validator);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        return new DispatchResult(new Response(request.getId(),
                true,
                "Список документов успешно получен",
                mapper.documentsToJson(service.findAll())),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.DOCUMENT_READ;
    }
}
