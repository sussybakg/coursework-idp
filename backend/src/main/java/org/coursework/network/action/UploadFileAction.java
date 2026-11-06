package org.coursework.network.action;

import lombok.extern.log4j.Log4j2;
import org.coursework.document.dto.DocumentDTO;
import org.coursework.document.dto.DocumentMetadata;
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
public class UploadFileAction extends DocumentAction {
    public UploadFileAction(DocumentService service, DocumentMapper mapper, MetadataValidator validator) {
        super(service, mapper, validator);
    }

    @Override
    public DispatchResult execute(Request request, RequestContext context) {
        DocumentMetadata metadata = mapper.readMetadata(request);
        validator.validate(metadata);
        byte[] content = request.getPayload();
        DocumentDTO documentDTO = service.upload(context.principal().id(), metadata.filename(), metadata.sha256(), metadata.format(), content);

        log.info("Загружен документ с storageKey = {}", documentDTO.storageKey());
        return new DispatchResult(new Response(request.getId(),
                true,
                "Документ " + documentDTO.originalFilename() + " успешно сохранен",
                documentDTO.storageKey()),
                new SessionChange.None());
    }

    @Override
    public Permission getPermission() {
        return Permission.DOCUMENT_CREATE;
    }
}
