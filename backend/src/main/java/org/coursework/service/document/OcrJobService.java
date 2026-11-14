package org.coursework.service.document;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.BadRequestException;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.extractors.PdfOcrExtractor;
import org.coursework.processing.extractors.TextExtractor;
import org.coursework.processing.ocr.PaddleOcr;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;

import java.util.Set;
import java.util.concurrent.*;

@Log4j2
public class OcrJobService implements AutoCloseable{
    private final ExecutorService pool;
    private final Set<String> running;

    private final DocumentRepository repository;
    private final DocumentStorage storage;
    private final TextExtractor extractor;
    private final PaddleOcr paddleOcr;

    public OcrJobService(DocumentRepository repository, DocumentStorage storage, PaddleOcr paddleOcr) {
        this.repository = repository;
        this.storage = storage;
        this.paddleOcr = paddleOcr;

        this.extractor = new PdfOcrExtractor(paddleOcr);
        pool = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(20), new ThreadPoolExecutor.AbortPolicy());
        running = ConcurrentHashMap.newKeySet();
    }

    public void start(Document document) {
        String key = document.getStorageKey();
        if (!running.add(key))
            throw new BadRequestException("Распознавание этого документа уже идёт");
        try {
            repository.updateStatus(key, DocumentStatus.PROCESSING);
            pool.execute(() -> run(key));
        } catch (RejectedExecutionException e) {
            running.remove(key);
            repository.updateStatus(key, DocumentStatus.UPLOADED);
            throw new BadRequestException("Очередь распознавания переполнена, повторите позже");
        } catch (Exception e) {
            running.remove(key);
            throw e;
        }
    }

    private void run(String key) {
        try {
            String text = extractor.extract(storage.read(key)).replace("\u0000", "");
            repository.updateDocumentText(key, text, TextSource.OCR);
        } catch (Exception e) {
            log.error("OCR не удался для {}", key, e);
            repository.updateStatus(key, DocumentStatus.FAILED);
        } finally {
            running.remove(key);
        }
    }

    @Override
    public void close() {
        paddleOcr.close();
        pool.shutdown();
        try {
            pool.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
