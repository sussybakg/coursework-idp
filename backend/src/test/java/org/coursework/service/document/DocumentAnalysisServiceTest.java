package org.coursework.service.document;

import java.util.List;
import java.util.Optional;
import org.coursework.exception.request.BadRequestException;
import org.coursework.model.dto.analysis.DocumentTextDTO;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;
import org.coursework.model.enums.user.Role;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.classification.Classifier;
import org.coursework.processing.analysis.fields.FieldExtractor;
import org.coursework.processing.analysis.summary.Summarizer;
import org.coursework.repository.document.DocumentRepository;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class DocumentAnalysisServiceTest {
    private final DocumentTextService texts = mock(DocumentTextService.class);
    private final DocumentRepository repository = mock(DocumentRepository.class);
    private final FieldExtractor fields = mock(FieldExtractor.class);
    private final Classifier classifier = mock(Classifier.class);
    private final DocumentAnalysisService service = new DocumentAnalysisService(texts, mock(DocumentService.class), repository,
            fields, classifier, mock(Summarizer.class));
    private final Principal owner = new Principal(1, "owner", Role.USER);

    @Test void classificationCarriesExactTextSnapshot() {
        when(texts.extractText("key", owner, false)).thenReturn(new DocumentTextDTO("old", TextSource.LAYER));
        when(repository.findFields("key", "old")).thenReturn(Optional.of(List.of()));
        when(classifier.classify("old", List.of())).thenReturn(new Classification(DocumentType.INVOICE, .8));
        doThrow(new BadRequestException("Text changed")).when(repository).updateDocumentType("key", "old", DocumentType.INVOICE);
        assertThrows(BadRequestException.class, () -> service.classify("key", owner, false));
        verify(repository).updateDocumentType("key", "old", DocumentType.INVOICE);
    }

    @Test void fieldExtractionCarriesExactTextSnapshot() {
        when(repository.findFields("key", "old")).thenReturn(Optional.empty());
        when(fields.extract("old")).thenReturn(List.of());
        doThrow(new BadRequestException("Text changed")).when(repository).saveFields("key", "old", List.of());
        assertThrows(BadRequestException.class, () -> service.fieldsOf("key", "old"));
        verify(repository).saveFields("key", "old", List.of());
    }
}
