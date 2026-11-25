package org.coursework.client.document;

import java.nio.file.Path;
import java.util.List;

import org.coursework.client.user.OperationResult;

/**
 * Операции с документами. Отказы сервера возвращаются как success = false,
 * проблемы связи — {@link org.coursework.client.network.ConnectionException}.
 */
public interface DocumentApi {

    /** При успехе в data лежит storageKey нового документа (клиент достаёт его из JSON ответа). */
    OperationResult upload(Path file);

    /** @throws IllegalArgumentException если ответ сервера не удалось разобрать */
    List<DocumentInfo> list();

    DownloadResult download(String storageKey);

    OperationResult delete(String storageKey);

    /** @param ocr true для сканов: текст распознаётся OCR вместо чтения текстового слоя (только PDF) */
    OperationResult classify(String storageKey, boolean ocr);

    OperationResult extractValues(String storageKey, boolean ocr);

    /** Текст документа целиком; при успехе лежит в data (клиент достаёт его из поля text JSON-ответа). */
    OperationResult extractText(String storageKey, boolean ocr);

    /** Экстрактивная суммаризация документа.
     * @param maxSentences максимальное число предложений в суммаризации */
    OperationResult summarize(String storageKey, boolean ocr, int maxSentences);

    /** Все дубликаты, доступные пользователю: сервер не принимает аргументов. */
    OperationResult findDuplicates();

    /**
     * Запустить распознавание документа в фоне: сервер отвечает сразу, а результат появляется позже.
     * Ход распознавания смотрят через {@link #status}.
     */
    OperationResult startOcr(String storageKey);

    StatusResult status(String storageKey);

    /**
     * Создать PDF-отчёт по документу. При успехе в data лежит номер отчёта (клиент достаёт его из JSON ответа).
     * @param ocr true, если отчёт строится по тексту OCR (распознавание должно быть уже выполнено)
     */
    OperationResult createReport(String storageKey, boolean ocr);

    /** Список отчётов текущего пользователя: JSON-массив в data. */
    OperationResult listReports();

    /** Скачать готовый отчёт: PDF лежит в content. Чужие отчёты сервер не отдаёт. */
    DownloadResult exportReport(long reportId);
}
