package org.coursework.client.ui.documents;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.document.DocumentStatus;
import org.coursework.client.document.DownloadResult;
import org.coursework.client.document.StatusResult;
import org.coursework.client.document.TableData;
import org.coursework.client.document.TableParser;
import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.Navigator;
import org.coursework.client.ui.NetworkCall;
import org.coursework.client.ui.Scheduler;
import org.coursework.client.user.OperationResult;

/** Логика вкладки «Документы». */
public class DocumentsPresenter {

    /** Вызов серверной операции анализа для выбранного документа. */
    @FunctionalInterface
    private interface Analysis {
        OperationResult run(String storageKey, boolean ocr);
    }

    /** Чем закончилась подготовка к OCR: текст уже есть, распознавание идёт или не удалось запустить. */
    private enum OcrKind { READY, RUNNING, FAILED }

    private record OcrOutcome(OcrKind kind, String message) {
        static OcrOutcome of(OcrKind kind) { return new OcrOutcome(kind, ""); }
        static OcrOutcome failed(String message) { return new OcrOutcome(OcrKind.FAILED, message); }
    }

    private static final String SELECT_FIRST = "Выберите документ в списке";
    private static final String TEXT_TITLE_PREFIX = "Текст документа: ";
    private static final long POLL_INTERVAL_MS = 2000;

    private final DocumentsView view;
    private final DocumentApi documentApi;
    private final Scheduler scheduler;
    private final NetworkCall call;

    /** Документы, для которых текст OCR уже получен в этой сессии: повторный OCR им не нужен. */
    private final Set<String> ocrReady = new HashSet<>();
    /** Номер последнего запуска OCR: опрос с устаревшим номером прекращается (выбран другой документ, документ удалён). */
    private int ocrGeneration;

    /** В таблице результата сейчас список отчётов: только тогда «Скачать отчёт» знает, что первый столбец — номер отчёта. */
    private boolean reportsListShown;

    public DocumentsPresenter(DocumentsView view, DocumentApi documentApi, BackgroundExecutor executor,
                              Scheduler scheduler, Navigator navigator) {
        this.view = view;
        this.documentApi = documentApi;
        this.scheduler = scheduler;
        this.call = new NetworkCall(executor, navigator, view::setBusy, view::showError);

        view.onUpload(this::upload);
        view.onRefresh(this::refresh);
        view.onDownload(this::download);
        view.onDelete(this::delete);
        view.onClassify(() -> analyze(documentApi::classify, "Классификация", "Значение"));
        view.onExtract(() -> analyze(documentApi::extractValues, "Извлечённые поля", "Значение"));
        view.onShowText(this::showText);
        view.onSummarize(this::summarize);
        view.onFindDuplicates(this::findDuplicates);
        view.onCreateReport(this::createReport);
        view.onShowReports(this::showReports);
        view.onDownloadReport(this::downloadReport);
        view.onSelectionChanged(() -> view.setOcrAvailable(view.selected().map(DocumentInfo::isPdf).orElse(true)));
        refresh();
    }

    private void refresh() {
        call.run(documentApi::list, (List<DocumentInfo> documents) -> {
            view.setDocuments(documents);
            view.showInfo("Документов: " + documents.size());
        });
    }

    private void upload() {
        view.chooseFileToUpload().ifPresent(file ->
                call.run(() -> documentApi.upload(file), result -> {
                    if (result.success()) {
                        view.showInfo(result.message());
                        refresh();
                    } else {
                        view.showError(result.message());
                    }
                }));
    }

    private void download() {
        view.selected().ifPresentOrElse(document ->
                view.chooseSaveFile(suggestedName(document)).ifPresent(target ->
                        call.run(() -> downloadTo(document, target), result -> {
                            if (result.success()) view.showInfo("Документ сохранён: " + target);
                            else view.showError(result.message());
                        })),
                () -> view.showError(SELECT_FIRST));
    }

    /** Выполняется в фоновом потоке: запрос к серверу и запись файла. */
    private DownloadResult downloadTo(DocumentInfo document, Path target) {
        DownloadResult result = documentApi.download(document.storageKey());
        if (!result.success()) return result;
        try {
            Files.write(target, result.content());
            return result;
        } catch (IOException e) {
            return new DownloadResult(false, "Не удалось сохранить файл: " + e.getMessage(), null, null);
        }
    }

    private void delete() {
        view.selected().ifPresentOrElse(document -> {
            if (!view.confirmDelete(document)) return;
            call.run(() -> documentApi.delete(document.storageKey()), result -> {
                if (result.success()) {
                    cancelOcrWaiting();
                    ocrReady.remove(document.storageKey());
                    reportsListShown = false;
                    view.clearResult();
                    view.showInfo(result.message());
                    refresh();
                } else {
                    view.showError(result.message());
                }
            });
        }, () -> view.showError(SELECT_FIRST));
    }

    /** Классификация и извлечение полей отличаются только вызовом API и заголовком таблицы. */
    private void analyze(Analysis operation, String title, String valueColumn) {
        view.selected().ifPresentOrElse(document -> {
            boolean ocr = ocrFor(document);
            withOcrText(document, ocr, () ->
                    call.run(() -> operation.run(document.storageKey(), ocr), result -> {
                        if (!result.success()) {
                            view.showError(result.message());
                            return;
                        }
                        TableData table = TableParser.parse(result.data(), valueColumn);
                        reportsListShown = false;
                        view.showTable(title + ": " + document, table);
                        if (table.isEmpty()) view.showInfo(title + ": ничего не найдено" + ocrHint(document, ocr));
                        else view.showInfo(result.message());
                    }));
        }, () -> view.showError(SELECT_FIRST));
    }

    private void summarize() {
        view.selected().ifPresentOrElse(document -> {
            boolean ocr = ocrFor(document);
            withOcrText(document, ocr, () ->
                    call.run(() -> documentApi.summarize(document.storageKey(), ocr, 10), result -> {
                        if (!result.success()) {
                            view.showError(result.message());
                            return;
                        }
                        String text = result.data() == null ? "" : result.data();
                        view.showText(TEXT_TITLE_PREFIX + document + (ocr ? " (OCR)" : ""), text);
                        if (text.isBlank()) view.showInfo("Текст не найден" + ocrHint(document, ocr));
                        else view.showInfo("Суммаризация: " + text.length());
                    }));
        }, () -> view.showError(SELECT_FIRST));
    }

    private void showText() {
        view.selected().ifPresentOrElse(document -> {
            boolean ocr = ocrFor(document);
            withOcrText(document, ocr, () ->
                    call.run(() -> documentApi.extractText(document.storageKey(), ocr), result -> {
                        if (!result.success()) {
                            view.showError(result.message());
                            return;
                        }
                        String text = result.data() == null ? "" : result.data();
                        view.showText(TEXT_TITLE_PREFIX + document + (ocr ? " (OCR)" : ""), text);
                        if (text.isBlank()) view.showInfo("Текст не найден" + ocrHint(document, ocr));
                        else view.showInfo("Текст получен, символов: " + text.length());
                    }));
        }, () -> view.showError(SELECT_FIRST));
    }

    private void findDuplicates() {
        call.run(documentApi::findDuplicates, result -> {
            if (!result.success()) {
                view.showError(result.message());
                return;
            }
            TableData table = TableParser.parse(result.data(), "Ключ документа");
            reportsListShown = false;
            view.showTable("Дубликаты", table);
            if (table.isEmpty()) view.showInfo("Дубликатов нет");
            else view.showInfo(result.message());
        });
    }

    // ----- отчёты -----

    /** Файл выбирается сразу при нажатии; если нужен OCR, отчёт создаётся после распознавания. */
    private void createReport() {
        view.selected().ifPresentOrElse(document -> {
            boolean ocr = ocrFor(document);
            view.chooseSaveReportFile(reportFileName(document)).ifPresent(target ->
                    withOcrText(document, ocr, () ->
                            call.run(() -> createAndSaveReport(document, ocr, target), result -> {
                                if (result.success()) view.showInfo(result.message());
                                else view.showError(result.message());
                            })));
        }, () -> view.showError(SELECT_FIRST));
    }

    /** Выполняется в фоновом потоке: создать отчёт на сервере, скачать PDF и записать в выбранный файл. */
    private OperationResult createAndSaveReport(DocumentInfo document, boolean ocr, Path target) {
        OperationResult created = documentApi.createReport(document.storageKey(), ocr);
        if (!created.success()) return created;
        long id;
        try {
            id = Long.parseLong(created.data());
        } catch (NumberFormatException e) {
            return new OperationResult(false, "Неожиданный ответ сервера: номер отчёта «" + created.data() + "»", null);
        }
        return saveReport(id, target, "Отчёт № " + id + " сохранён: " + target);
    }

    private OperationResult saveReport(long id, Path target, String successMessage) {
        DownloadResult pdf = documentApi.exportReport(id);
        if (!pdf.success()) return new OperationResult(false, "Не удалось скачать отчёт № " + id + ": " + pdf.message(), null);
        try {
            Files.write(target, pdf.content());
            return new OperationResult(true, successMessage, null);
        } catch (IOException e) {
            return new OperationResult(false, "Не удалось сохранить файл: " + e.getMessage(), null);
        }
    }

    private void showReports() {
        call.run(documentApi::listReports, result -> {
            if (!result.success()) {
                view.showError(result.message());
                return;
            }
            TableData table = TableParser.parse(result.data(), "Отчёт");
            reportsListShown = !table.isEmpty();
            view.showTable("Мои отчёты", table);
            if (table.isEmpty()) view.showInfo("Отчётов пока нет");
            else view.showInfo(result.message() + ". Выберите отчёт в таблице и нажмите «Скачать отчёт…»");
        });
    }

    private void downloadReport() {
        if (!reportsListShown) {
            view.showError("Нажмите «Мои отчёты» и выберите отчёт в таблице");
            return;
        }
        view.selectedResultRow().ifPresentOrElse(row -> {
            long id;
            try {
                id = Long.parseLong(row.get(0));
            } catch (RuntimeException e) {
                view.showError("Не удалось определить номер отчёта. Обновите список кнопкой «Мои отчёты»");
                return;
            }
            view.chooseSaveReportFile("report-" + id + ".pdf").ifPresent(target ->
                    call.run(() -> saveReport(id, target, "Отчёт № " + id + " сохранён: " + target), result -> {
                        if (result.success()) view.showInfo(result.message());
                        else view.showError(result.message());
                    }));
        }, () -> view.showError("Выберите отчёт в таблице"));
    }

    /** «Отчёт_договор.pdf» для документа «договор.docx». */
    private static String reportFileName(DocumentInfo document) {
        String name = suggestedName(document);
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        return "Отчёт_" + base + ".pdf";
    }

    // ----- фоновое распознавание -----

    /**
     * Выполняет action, когда у документа есть нужный текст. Без OCR это сразу. С OCR: если текст
     * распознавания уже есть, тоже сразу; иначе запускается распознавание, статус опрашивается,
     * и action выполняется после его завершения.
     */
    private void withOcrText(DocumentInfo document, boolean ocr, Runnable action) {
        if (!ocr || ocrReady.contains(document.storageKey())) {
            action.run();
            return;
        }
        int generation = ++ocrGeneration;
        view.setWaiting(false);                       // индикатор прошлого ожидания не должен остаться
        call.run(() -> startOrJoinOcr(document.storageKey()), outcome -> {
            switch (outcome.kind()) {
                case READY -> {
                    ocrReady.add(document.storageKey());
                    action.run();
                }
                case RUNNING -> waitForOcr(document, generation, action);
                case FAILED -> view.showError(outcome.message());
            }
        });
    }

    /** Выполняется в фоновом потоке: смотрит состояние и при необходимости запускает распознавание. */
    private OcrOutcome startOrJoinOcr(String storageKey) {
        StatusResult status = documentApi.status(storageKey);
        if (!status.success()) return OcrOutcome.failed(status.message());
        DocumentStatus state = status.status();
        if (state.hasOcrText()) return OcrOutcome.of(OcrKind.READY);
        if (state.isProcessing()) return OcrOutcome.of(OcrKind.RUNNING);   // уже идёт, например после перезахода
        OperationResult start = documentApi.startOcr(storageKey);
        return start.success() ? OcrOutcome.of(OcrKind.RUNNING) : OcrOutcome.failed(start.message());
    }

    private void waitForOcr(DocumentInfo document, int generation, Runnable action) {
        view.setWaiting(true);
        view.showNeutral("Идёт распознавание «" + document + "». Можно продолжать работу, результат появится сам.");
        scheduler.after(POLL_INTERVAL_MS, () -> poll(document, generation, action));
    }

    private void poll(DocumentInfo document, int generation, Runnable action) {
        if (generation != ocrGeneration) return;
        call.runQuiet(() -> documentApi.status(document.storageKey()), result -> {
            if (generation != ocrGeneration) return;
            if (!result.success()) {
                stopWaiting(result.message());
                return;
            }
            DocumentStatus state = result.status();
            if (state.isProcessing()) {
                scheduler.after(POLL_INTERVAL_MS, () -> poll(document, generation, action));
            } else if (state.isProcessed()) {
                ocrReady.add(document.storageKey());
                view.setWaiting(false);
                action.run();
            } else if (state.isFailed()) {
                stopWaiting("Распознавание не удалось. Попробуйте ещё раз или проверьте файл");
            } else {
                stopWaiting("Неожиданное состояние документа: " + state.state());
            }
        }, () -> view.setWaiting(false));
    }

    private void stopWaiting(String errorMessage) {
        view.setWaiting(false);
        view.showError(errorMessage);
    }

    private void cancelOcrWaiting() {
        ocrGeneration++;
        view.setWaiting(false);
    }

    // ----- вспомогательное -----

    /** OCR возможен только для PDF, даже если флажок остался отмеченным от прошлого документа. */
    private boolean ocrFor(DocumentInfo document) {
        return view.ocrRequired() && document.isPdf();
    }

    /** Пустой результат у PDF без OCR чаще всего значит скан без текстового слоя. */
    private static String ocrHint(DocumentInfo document, boolean ocr) {
        return document.isPdf() && !ocr ? ". Если это скан, включите «Распознавать через OCR»" : "";
    }

    /** Имя файла из списка не считается путём: берём только последнюю часть. */
    private static String suggestedName(DocumentInfo document) {
        String name = document.filename().isEmpty() ? "document" : document.filename();
        return Path.of(name).getFileName().toString();
    }
}
