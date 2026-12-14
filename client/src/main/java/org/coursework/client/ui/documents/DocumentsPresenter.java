package org.coursework.client.ui.documents;

import java.nio.file.Path;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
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
import org.coursework.client.table.TableParser;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.async.Scheduler;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.ReviewFiles;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.client.user.OperationResult;

public final class DocumentsPresenter {
    private static final ObjectMapper JSON = new ObjectMapper();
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
        prepare(document, ocr, false, () -> report.accept(document, ocr));
    }

    private void refresh(String key) {
        call.run(api::list, documents -> view.setDocuments(documents, key, key != null));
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
            Path local = api.localPath(document.storageKey());
            if (target == null && local != null) return ReviewFiles.open(local);
            return ReviewFiles.deliver(api.download(document.storageKey()), document.filename(), target);
        }, result -> view.notification(result.message(), false));
    }

    private void analyze() {
        DocumentInfo document = view.selected();
        if (document == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        boolean refreshText = view.refreshText();
        prepare(document, ocr, refreshText, () -> run(() -> api.analyze(document.storageKey(), ocr), result -> {
            JsonNode data = JSON.readTree(result.data());
            String output = "Классификация\n" + format(data.path("classification").toString())
                    + "\n\nКраткое содержание\n" + data.path("summary").asString("");
            apply(document, new Analysis(output, TableParser.parse(data.path("fields").toString(), "Значение"),
                    data.path("text").asString(""), null));
        }));
    }

    private void partial(boolean classification) {
        DocumentInfo doc = view.selected();
        if (doc == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        prepare(doc, ocr, false, () -> run(() -> classification ? api.classify(doc.storageKey(), ocr)
                : api.extractValues(doc.storageKey(), ocr), result -> {
            Analysis previous = analyses.get(doc.storageKey());
            apply(doc, new Analysis(classification ? format(result.data()) : "Реквизиты документа",
                    classification ? null : TableParser.parse(result.data(), "Значение"),
                    previous == null ? null : previous.text(), null));
        }));
    }

    private void validateFields() {
        DocumentInfo doc = view.selected();
        if (doc == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        prepare(doc, ocr, false, () -> run(() -> api.validate(doc.storageKey(), ocr), result -> {
            JsonNode data = JSON.readTree(result.data());
            DocumentDialogs.validation(view.root(), doc.filename(), data);
        }));
    }

    private void statistics() {
        run(api::statistics, result -> {
            JsonNode data = JSON.readTree(result.data());
            DocumentDialogs.statistics(view.root(), data);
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
        prepare(document, ocr, false, summarize);
    }

    private void extractText() {
        DocumentInfo document = view.selected();
        if (document == null || waitingForOcr) return;
        boolean ocr = view.useOcr();
        Runnable extract = () -> run(() -> api.extractText(document.storageKey(), ocr), result -> {
            Analysis previous = analyses.get(document.storageKey());
            apply(document, new Analysis(previous == null ? null : previous.result(), previous == null ? null : previous.fields(),
                    result.data(), null));
            if (view.selected() != null && view.selected().storageKey().equals(document.storageKey())) view.showTextTab();
        });
        if (allowAnalysis) prepare(document, ocr, view.refreshText(), extract);
        else extract.run();
    }

    private void duplicates() {
        run(api::findDuplicates, result -> {
            String duplicates = format(result.data());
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
        run(() -> api.prepare(document.storageKey(), ocr, refresh), result -> {
            if (refresh) analyses.remove(document.storageKey());
            switch (JSON.readTree(result.data()).asString("")) {
                case "READY" -> continuation.run();
                case "WAIT" -> waitForOcr(document, continuation, 150);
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

    private static String format(String data) {
        TableData table = TableParser.parse(data, "Значение");
        return table.rows().stream().map(row -> String.join(", ", row)).collect(java.util.stream.Collectors.joining("\n"));
    }
}
