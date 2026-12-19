package org.coursework.service.document;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.request.BadRequestException;
import org.coursework.model.entity.document.Document;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.TextSource;
import org.coursework.processing.extractors.TextExtractor;
import org.coursework.repository.document.DocumentRepository;
import org.coursework.storage.DocumentStorage;

@Log4j2
public class OcrJobService implements AutoCloseable {
	private static final int QUEUE_CAPACITY = 20;
	private static final long SHUTDOWN_WAIT_SECONDS = 30;

	private final ExecutorService pool = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(QUEUE_CAPACITY), new ThreadPoolExecutor.AbortPolicy());
	private final Set<String> running = ConcurrentHashMap.newKeySet();
	private final DocumentRepository repository;
	private final DocumentStorage storage;
	private final Map<DocumentFormat, TextExtractor> extractors;

	public OcrJobService(@NonNull DocumentRepository repository, @NonNull DocumentStorage storage, @NonNull Map<DocumentFormat, TextExtractor> extractors) {
		this.repository = repository;
		this.storage = storage;
		this.extractors = Map.copyOf(extractors);
	}

	public void start(Document document) {
		String key = document.getStorageKey();
		TextExtractor extractor = extractors.get(document.getFormat());
		if (extractor == null)
			throw new BadRequestException("OCR недоступен для этого формата");
		if (!running.add(key))
			throw new BadRequestException("Распознавание этого документа уже идёт");
		DocumentStatus previous = document.getStatus();
		boolean statusChanged = false;
		try {
			repository.updateStatus(key, DocumentStatus.PROCESSING);
			statusChanged = true;
			pool.execute(() -> run(key, extractor));
		} catch (RuntimeException e) {
			try {
				if (statusChanged) {
					repository.updateStatus(key, previous);
				}
			} catch (RuntimeException rollbackFailure) {
				e.addSuppressed(rollbackFailure);
			} finally {
				running.remove(key);
			}
			if (e instanceof RejectedExecutionException) {
				throw new BadRequestException("Очередь распознавания переполнена, повторите позже", e);
			}
			throw e;
		}
	}

	private void run(String key, TextExtractor extractor) {
		try {
			String text = extractor.extract(storage.read(key)).replace("\u0000", "");
			if (text.isBlank())
				throw new org.coursework.exception.document.OcrException("Текст не распознан");
			repository.updateDocumentText(key, text, TextSource.OCR);
		} catch (Exception | OutOfMemoryError e) {
			markFailed(key);
			log.error("OCR не удался для {}", key, e);
		} finally {
			running.remove(key);
		}
	}

	private void markFailed(String key) {
		try {
			repository.updateStatus(key, DocumentStatus.FAILED);
		} catch (RuntimeException e) {
			log.error("Не удалось отметить документ {} как FAILED", key, e);
		}
	}

	@Override
	public void close() {
		pool.shutdown();
		try {
			if (!pool.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
				pool.shutdownNow();
			}
		} catch (InterruptedException e) {
			pool.shutdownNow();
			Thread.currentThread().interrupt();
		}
	}
}
