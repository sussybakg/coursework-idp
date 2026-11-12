package org.coursework.network.action.document;

import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
import org.coursework.model.dto.document.DocumentDTO;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;
import org.coursework.service.document.DocumentService;

@Log4j2
public class FindAllDocumentsAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;

	public FindAllDocumentsAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		List<DocumentDTO> documents = service.findAll(context.principal());
		log.info("Список документов успешно получен");
		return new DispatchResult(new Response(request.getId(), true, "Список документов успешно получен", mapper
		    .documentsToJson(documents)), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_READ;
	}
}
