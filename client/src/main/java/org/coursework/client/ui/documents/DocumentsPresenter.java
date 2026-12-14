package org.coursework.client.ui.documents;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.MenuItem;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.table.TableData;
import org.coursework.client.table.Labels;
import org.coursework.client.network.ApiResult;
import org.coursework.processing.analysis.classification.Classification;
import org.coursework.processing.analysis.fields.ExtractedField;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.async.Scheduler;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.ReviewFiles;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.client.user.OperationResult;

public final class DocumentsPresenter {
    private final boolean allowAnalysis;
    private record Analysis(String result, TableData fields, String text, String error) {}

    private final DocumentsView view;
    private final DocumentApi api;
    private final NetworkCall call;
    private final Scheduler scheduler;
    private final BiConsumer<DocumentInfo, Boolean> report;
    private final Map<String, Analysis> analyses = new HashMap<>();
    private int previewGeneration;
    private boolean waitingForOcr;

    public DocumentsPresenter(DocumentsView view, DocumentApi api, BackgroundExecutor executor,
                              Scheduler scheduler, Navigator navigator, Set<String> permissions,
                              BiConsumer<DocumentInfo, Boolean> report) {
        this.view = view;
        this.api = api;
        allowAnalysis = permissions.contains("DOCUMENT_ANALYSIS");
        this.scheduler = scheduler;
        this.report = report;
        call = new NetworkCall(executor, navigator, busy -> view.setBusy(busy || waitingForOcr), this::error);
        view.onSelection(this::selected);
        view.onRetry(() -> loadPreview(view.selected()));
        view.upload.setOnAction(event -> upload());
        view.open.setOnAction(event -> deliver(null));
        view.analyzeRight.setOnAction(event -> analyze());
        view.report.setOnAction(event -> createReport(view.selected(), view.useOcr()));
        List<MenuItem> actions = new ArrayList<>();
        actions.add(action("Обновить список", () -> refresh(null)));
        actions.add(action("Скачать документ", () -> {
            DocumentInfo document = view.selected();
            if (document == null) return;
            Path target = ReviewFiles.choose(view.root(), "Скачать документ", document.filename());
            if (target != null) deliver(target);
        }));
        actions.add(action("Извлечь текст", this::extractText));
        if (allowAnalysis) {
            view.statistics.setOnAction(event -> statistics());
            actions.add(action("Проверить реквизиты", this::validateFields));
            actions.add(action("Определить тип", () -> partial(true)));
            actions.add(action("Извлечь реквизиты", () -> partial(false)));
            actions.add(action("Показать краткое содержание", this::summarize));
            actions.add(action("Найти дубликаты", this::duplicates));
        }
        if (permissions.contains("DOCUMENT_DELETE")) actions.add(action("Удалить документ", this::delete));
        view.installActions(actions);
        refresh(null);
    }

    public void createSelectedReport(DocumentInfo document) {
        if (document == null) return;
        view.selectDocument(document);
        createReport(document, false);
    }

    private void createReport(DocumentInfo document, boolean ocr) {
        if (document == null || waitingForOcr) return;
        prepare(document, ocr, view.refreshText(), () -> {
            report.accept(document, ocr);
        });
    }

    private void refresh(String key) {
        call.run(api::list, documents -> view.setDocuments(documents, key, key != null));
    }

    public void reloadMetadata() {
        call.runQuiet(api::list, documents -> view.setDocuments(documents, null, false), () -> {});
    }

    private void selected(DocumentInfo document) {
        view.clearNotification();
        Analysis cached = document == null ? null : analyses.get(document.storageKey());
        view.setAnalysis(cached == null ? null : cached.result(), cached == null ? null : cached.fields(),
                cached == null ? null : cached.text());
        if (cached != null && cached.error() != null) error(cached.error());
        loadPreview(document);
    }

    private void loadPreview(DocumentInfo document) {
        int generation = ++previewGeneration;
        if (document == null) {
            view.showPreview(null, null);
            return;
        }
        view.loading();
        call.runQuiet(() -> DocumentPreview.load(document, api), output -> {
            if (generation == previewGeneration) view.showPreview(document, output);
        }, () -> {
            if (generation == previewGeneration) {
                view.showPreview(document, new DocumentPreview(DocumentPreview.Mode.ERROR, null, null, false,
                        "Файл недоступен. Повторите попытку."));
            }
        });
    }

    private void upload() {
        Path file = ReviewFiles.choose(view.root(), "Загрузить документ", null);
        if (file == null) return;
        run(() -> api.upload(file), result -> refresh(result.data()));
    }

    private void deliver(Path target) {
        DocumentInfo document = view.selected();
        if (document == null) return;
        run(() -> {
            return ReviewFiles.deliver(api.download(document.storageKey()), document.filename(), target);
        }, result -> view.notification(result.message(), false));
    }

    private void analyze() {
        DocumentInfo document = view.selected();
        if (document == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        boolean refreshText = view.refreshText();
        prepare(document, ocr, refreshText, () -> runTyped(() -> api.analyze(document.storageKey(), ocr), result -> {
            String output = "Классификация\n" + formatClassification(result.classification())
                    + "\n\nКраткое содержание\n" + result.summary();
            apply(document, new Analysis(output, fieldTable(result.fields()), result.text(), null));
        }));
    }

    private void partial(boolean classification) {
        DocumentInfo doc = view.selected();
        if (doc == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        prepare(doc, ocr, view.refreshText(), () -> {
            if (classification) {
                runTyped(() -> api.classify(doc.storageKey(), ocr), result -> {
                    Analysis previous = analyses.get(doc.storageKey());
                    apply(doc, new Analysis(formatClassification(result), previous == null ? null : previous.fields(),
                            previous == null ? null : previous.text(), null));
                });
            } else {
                runTyped(() -> api.extractValues(doc.storageKey(), ocr), result -> {
                    Analysis previous = analyses.get(doc.storageKey());
                    apply(doc, new Analysis("Реквизиты документа", fieldTable(List.of(result)),
                            previous == null ? null : previous.text(), null));
                });
            }
        });
    }

    private void validateFields() {
        DocumentInfo doc = view.selected();
        if (doc == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        prepare(doc, ocr, view.refreshText(), () -> runTyped(() -> api.validate(doc.storageKey(), ocr), result -> {
            DocumentDialogs.validation(view.root(), doc.filename(), result);
            reloadMetadata();
        }));
    }

    private void statistics() {
        runTyped(api::statistics, result -> {
            DocumentDialogs.statistics(view.root(), result);
        });
    }

    private void apply(DocumentInfo document, Analysis output) {
        analyses.put(document.storageKey(), output);
        if (view.selected() != null && view.selected().storageKey().equals(document.storageKey())) {
            view.setAnalysis(output.result(), output.fields(), output.text());
            view.showResultTab();
            if (output.error() != null) error(output.error());
            else view.clearNotification();
        }
        reloadMetadata();
    }

    private void summarize() {
        DocumentInfo document = view.selected();
        if (document == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        Runnable summarize = () -> run(() -> api.summarize(document.storageKey(), ocr), result -> {
            Analysis previous = analyses.get(document.storageKey());
            apply(document, new Analysis("Краткое содержание\n" + result.data(),
                    previous == null ? null : previous.fields(), previous == null ? null : previous.text(), null));
        });
        prepare(document, ocr, view.refreshText(), summarize);
    }

    private void extractText() {
        DocumentInfo document = view.selected();
        if (document == null || waitingForOcr) return;
        if (document.isImage() && !allowAnalysis) {
            error("Для извлечения текста из изображения требуется право анализа");
            return;
        }
        boolean ocr = view.useOcr();
        Runnable extract = () -> run(() -> api.extractText(document.storageKey(), ocr), result -> {
            Analysis previous = analyses.get(document.storageKey());
            apply(document, new Analysis(previous == null ? null : previous.result(), previous == null ? null : previous.fields(),
                    result.data(), null));
            if (view.selected() != null && view.selected().storageKey().equals(document.storageKey())) view.showTextTab();
        });
        if (allowAnalysis) prepare(document, ocr, view.refreshText(), extract);
        else run(() -> api.extractText(document.storageKey(), ocr, view.refreshText()), result -> {
            apply(document, new Analysis(null, null, result.data(), null));
            view.showTextTab();
        });
    }

    private void duplicates() {
        runTyped(api::findDuplicates, result -> {
            String duplicates = java.util.Arrays.stream(result).map(d -> d.originalFilename()).collect(java.util.stream.Collectors.joining(", "));
            view.notification(duplicates.isBlank() ? "Дубликаты не найдены." : "Дубликаты: " + duplicates, false);
        });
    }

    private void delete() {
        DocumentInfo document = view.selected();
        if (document == null || waitingForOcr) return;
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, "Удалить «" + document.filename() + "»?",
                ButtonType.OK, ButtonType.CANCEL);
        dialog.setTitle("Удаление документа");
        dialog.setHeaderText(null);
        Dialogs.attach(dialog, view.root());
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        run(() -> api.delete(document.storageKey()), result -> {
            analyses.remove(document.storageKey());
            refresh(null);
        });
    }

    private void prepare(DocumentInfo document, boolean ocr, boolean refresh, Runnable continuation) {
        runTyped(() -> api.prepare(document.storageKey(), ocr, refresh), result -> {
            if (refresh) {
                analyses.remove(document.storageKey());
                if (view.selected() != null && view.selected().storageKey().equals(document.storageKey()))
                    view.setAnalysis(null, null, null);
            }
            switch (result) {
                case READY -> continuation.run();
                case WAIT -> waitForOcr(document, continuation, 150);
                default -> error("Неизвестный ответ сервера при подготовке текста");
            }
        });
    }

    private void waitForOcr(DocumentInfo document, Runnable continuation, int attempts) {
        waitingForOcr = true;
        view.setBusy(true);
        view.notification("Идёт распознавание текста.", false);
        scheduler.after(2000, () -> call.runQuiet(() -> api.status(document.storageKey()), result -> {
            if (result.success() && result.status().isProcessing() && attempts > 1) {
                waitForOcr(document, continuation, attempts - 1);
            } else {
                finishOcr();
                if (result.success()) view.updateDocumentStatus(document.storageKey(), result.status().state());
                reloadMetadata();
                if (result.success() && result.status().ocrReady()) continuation.run();
                else error(result.success() ? "Распознавание не завершилось успешно." : result.message());
            }
        }, this::finishOcr));
    }

    private void finishOcr() {
        waitingForOcr = false;
        view.clearNotification();
        view.setBusy(false);
    }

    private void run(Supplier<OperationResult> operation, Consumer<OperationResult> success) {
        view.clearNotification();
        call.run(operation, result -> {
            if (result.success()) success.accept(result);
            else error(result.message());
        });
    }

    private void error(String message) { view.notification(message, true); }

    private static MenuItem action(String title, Runnable command) {
        MenuItem item = new MenuItem(title);
        item.setOnAction(event -> command.run());
        return item;
    }

    private <T> void runTyped(Supplier<ApiResult<T>> operation, Consumer<T> success) {
        view.clearNotification();
        call.run(operation, result -> {
            if (result.success()) success.accept(result.data());
            else error(result.message());
        });
    }

    private static String formatClassification(Classification value) {
        return Labels.value(value.type().name()) + ", " + Math.round(value.confidence() * 100) + "%";
    }

    private static TableData fieldTable(List<ExtractedField> fields) {
        return new TableData(List.of("Тип", "Значение", "Название"), fields.stream()
                .map(f -> List.of(Labels.value(f.type().name()), f.value(), f.label() == null ? "" : f.label()))
                .toList());
    }
}
