package org.coursework.network.action.document;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.model.dto.document.DocumentMetadata;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;
import org.coursework.validator.document.MetadataValidator;

@Log4j2
public class UploadDocumentAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;
	private final MetadataValidator validator;

	public UploadDocumentAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper, @NonNull MetadataValidator validator) {
		this.service = service;
		this.mapper = mapper;
		this.validator = validator;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		DocumentMetadata metadata = mapper.readMetadata(request);
		byte[] content = request.getPayload();
		validator.validate(metadata, content);

		DocumentDTO documentDTO = service.upload(context.principal(), metadata.filename(), metadata.sha256(), metadata.format(), content);
		log.info("Загружен документ с storageKey = {}", documentDTO.storageKey());
		return new DispatchResult(new Response(request.getId(), true, "Документ " + documentDTO.originalFilename() + " успешно сохранен",
                mapper.storageKeyToJson(documentDTO.storageKey())), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_CREATE;
	}
}
