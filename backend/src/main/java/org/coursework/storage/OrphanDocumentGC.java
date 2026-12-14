package org.coursework.storage;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.document.StorageException;
import org.coursework.repository.document.DocumentRepository;

@Log4j2
public class OrphanDocumentGC {
	private final java.util.function.Supplier<List<String>> keys;
	private final LocalDocumentStorage storage;
	private final Duration gracePeriod;
	private final int batchLimit;
	private final boolean dryRun;

	private final AtomicBoolean running = new AtomicBoolean(false);

	public OrphanDocumentGC(DocumentRepository documentRepository, LocalDocumentStorage storage, Duration gracePeriod, int batchLimit, boolean dryRun) {
		this(documentRepository::findAllStorageKeys, storage, gracePeriod, batchLimit, dryRun);
	}

	public OrphanDocumentGC(java.util.function.Supplier<List<String>> keys, LocalDocumentStorage storage, Duration gracePeriod, int batchLimit,
	    boolean dryRun) {
		this.keys = keys;
		this.storage = storage;
		this.gracePeriod = gracePeriod;
		this.batchLimit = batchLimit;
		this.dryRun = dryRun;
	}

	public void collect() {
		if (!running.compareAndSet(false, true)) {
			return;
		}
		try {
			synchronized (storage) {
				doCollect();
			}
		} finally {
			running.set(false);
		}
	}

	private void doCollect() {
		log.info("Начата сборка мусора в хранилище");
		Set<String> knownKeys = new HashSet<>(keys.get());
		Instant threshold = Instant.now().minus(gracePeriod);

		List<StoredFile> candidates;
		try (var files = storage.listAll()) {
			candidates = files.filter(f -> f.lastModified().isBefore(threshold)).filter(f -> !knownKeys.contains(f.key())).limit(batchLimit).toList();
		}

		if (candidates.isEmpty()) {
			log.info("Сборка мусора завершена, кандидатов на удаление нет.");
			return;
		}

		int deleted = 0;
		for (StoredFile f : candidates) {
			if (dryRun) {
				deleted++;
				continue;
			}
			try {
				storage.delete(f.key());
				deleted++;
			} catch (StorageException e) {
				log.warn("GC: не удалось удалить {}: {}", f.key(), e.getMessage());
			}
		}

		log.info("Сборка мусора завершена. Удалено файлов: {}", deleted);
	}
}
