package org.coursework.network.action.document;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.mapper.document.DocumentMapper;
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
public class FindDuplicatesAction implements Action {
	private final DocumentService service;
	private final DocumentMapper mapper;
	private final MetadataValidator validator;

	public FindDuplicatesAction(@NonNull DocumentService service, @NonNull DocumentMapper mapper, @NonNull MetadataValidator validator) {
		this.service = service;
		this.mapper = mapper;
		this.validator = validator;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		String data = mapper.documentsToJson(service.findDuplicates(context.principal()));
		log.info("Список дубликатов успешно получен");
		return new DispatchResult(new Response(request.getId(), true, "Список дубликатов успешно получен", data), new SessionChange.None());
	}

	@Override
	public Permission getPermission() {
		return Permission.DOCUMENT_READ;
	}
}
