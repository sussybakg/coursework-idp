package org.coursework.client.document;

import org.coursework.client.network.ConnectionException;
import org.coursework.client.user.OperationResult;

import java.nio.file.Path;
import java.util.List;

/**
 * Операции с документами. Отказы сервера возвращаются как success = false,
 * проблемы связи — {@link ConnectionException}.
 */
public interface DocumentApi {
    /** При успехе в data лежит storageKey нового документа. */
    OperationResult upload(Path file);

    /** @throws IllegalArgumentException если ответ сервера не удалось разобрать */
    List<DocumentInfo> list();

    DownloadResult download(String storageKey);

    OperationResult delete(String storageKey);

    OperationResult classify(String storageKey);

    OperationResult extractValues(String storageKey);

    /** Документы, совпадающие с выбранным. Формат списка в data разбирает {@link TableParser}. */
    OperationResult findDuplicates(String storageKey);
}
