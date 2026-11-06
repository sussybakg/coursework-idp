package org.coursework.network.action;

import org.coursework.document.mapper.DocumentMapper;
import org.coursework.document.service.DocumentService;
import org.coursework.document.validator.MetadataValidator;

public abstract class DocumentAction implements Action {
    protected final DocumentService service;
    protected final DocumentMapper mapper;
    protected final MetadataValidator validator;

    public DocumentAction(DocumentService service, DocumentMapper mapper, MetadataValidator validator) {
        this.service = service;
        this.mapper = mapper;
        this.validator = validator;
    }
}
