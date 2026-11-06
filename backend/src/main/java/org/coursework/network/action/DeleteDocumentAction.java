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
import org.coursework.user.enums.Role;

public class DeleteDocumentAction extends DocumentAction {
    public DeleteDocumentAction(DocumentService service, DocumentMapper mapper, MetadataValidator validator) {
        super(service, mapper, validator);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        String storageKey = mapper.readStorageKey(request);
        service.delete(storageKey, context.principal());
        return new DispatchResult(new Response(request.getId(),
                true,
                "Удален документ с storageKey = " + storageKey,
                null),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.DOCUMENT_DELETE;
    }
}
