package org.coursework.client.ui.reports;

import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.PageState;
import org.coursework.client.ui.common.ReviewFiles;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.client.user.OperationResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.coursework.client.ui.common.ReviewUi.*;

public final class ReportsView {
    private record Report(long id, String title, String source, String created, String status, String extension) {
        String filename() { return "report-" + id + "." + extension; }
    }

    private final VBox root = new VBox(16);
    private final PageState state = new PageState();
    private final ObservableList<Report> all = FXCollections.observableArrayList();
    private final FilteredList<Report> filtered = new FilteredList<>(all);
    private final TableView<Report> table = new TableView<>(filtered);
    private final TextField search = search("Поиск по отчётам");
    private final Button create = button("Сформировать отчёт", "primary");
    private final Button open = button("Открыть", "secondary");
    private final Button download = button("Скачать", "secondary");
    private final Button delete = button("Удалить", "danger");
    private final VBox details = new VBox(10);
    private final Label message = label("", "meta");
    private final DocumentApi api;
    private final ObservableList<DocumentInfo> documents;
    private final NetworkCall call;
    private boolean busy;

    public ReportsView(DocumentApi api, BackgroundExecutor executor, Navigator navigator,
                       ObservableList<DocumentInfo> documents) {
        this.api = api;
        this.documents = documents;
        this.call = new NetworkCall(executor, navigator, this::setBusy, this::showError);

        root.getStyleClass().add("page");
        table(table, "Отчётов пока нет. Сформируйте первый отчёт.");
        table.getColumns().setAll(List.of(
                column("Название", 320, report -> new Label(report.title())),
                column("Документ", 280, report -> new Label(sourceName(report))),
                column("Дата", 145, report -> label(date(report.created()), "mono")),
                column("Статус", 150, ReportsView::status)));
        VBox.setVgrow(table, Priority.ALWAYS);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> updateDetails());
        search.textProperty().addListener((obs, previous, current) -> filter());
        documents.addListener((javafx.beans.InvalidationListener) ignored -> {
            filter();
            table.refresh();
            updateDetails();
        });
        details.getStyleClass().addAll("card", "padded-card", "report-details");
        message.managedProperty().bind(message.visibleProperty());
        message.setWrapText(true);
        message.setVisible(false);
        root.getChildren().setAll(row(searchBox(search), spacer(), create), table, details, message);
        create.setOnAction(event -> chooseSource());
        open.setOnAction(event -> deliver(null));
        download.setOnAction(event -> {
            Report report = selected();
            if (report == null) return;
            Path target = ReviewFiles.choose(root, "Скачать отчёт", report.filename());
            if (target != null) deliver(target);
        });
        delete.setOnAction(event -> delete());
        updateDetails();
        refresh(null);
    }

    public Parent root() { return root; }
    public PageState state() { return state; }

    private void filter() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        filtered.setPredicate(report -> report.title().toLowerCase(Locale.ROOT).contains(query)
                || sourceName(report).toLowerCase(Locale.ROOT).contains(query));
    }

    public void createFor(DocumentInfo document, boolean ocr) {
        if (document == null) return;
        message.setVisible(false);
        call.run(() -> api.createReport(document.storageKey(), ocr), result -> {
            if (result.success()) {
                search.clear();
                Long id = null;
                try {
                    id = Long.valueOf(result.data());
                } catch (NumberFormatException ignored) {
                    // Older servers can return a successful response without a usable row ID.
                }
                refresh(id);
            } else {
                showError(result.message());
            }
        });
    }

    private void chooseSource() {
        List<DocumentInfo> items = List.copyOf(documents);
        if (items.isEmpty()) {
            showError("Сначала загрузите документ.");
            return;
        }
        ChoiceDialog<DocumentInfo> dialog = new ChoiceDialog<>(items.get(0), items);
        dialog.setTitle("Сформировать отчёт");
        dialog.setHeaderText(null);
        dialog.setContentText("Документ");
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText("Сформировать");
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Отмена");
        Dialogs.attach(dialog, root).showAndWait().ifPresent(document -> createFor(document, false));
    }

    private void refresh(Long select) {
        Long key = select == null && selected() != null ? Long.valueOf(selected().id()) : select;
        call.run(() -> {
            OperationResult result = api.listReports();
            if (!result.success()) throw new IllegalStateException(result.message());
            return parse(result.data());
        }, reports -> {
            all.setAll(reports);
            filtered.stream().filter(report -> Objects.equals(key, report.id())).findFirst()
                    .ifPresent(table.getSelectionModel()::select);
            if (selected() == null && key == null && !filtered.isEmpty()) table.getSelectionModel().selectFirst();
            String month = YearMonth.now().toString();
            long count = all.stream().filter(report -> report.created().startsWith(month)).count();
            state.summary("Отчётов: " + all.size() + ", За месяц: " + count);
            updateDetails();
        });
    }

    private void updateDetails() {
        Report selected = selected();
        if (selected == null) {
            details.getChildren().setAll(label("Выберите отчёт, чтобы увидеть детали", "muted"));
        } else {
            HBox data = row(pair("Название", label(selected.title())),
                    pair("Документ", label(sourceName(selected))),
                    pair("Дата", label(date(selected.created()), "mono")), pair("Статус", status(selected)));
            data.setSpacing(28);
            details.getChildren().setAll(label("Детали выбранного отчёта", "subheading"), data,
                    row(open, download, delete));
        }
        boolean unavailable = selected == null || !selected.status().equals("READY");
        open.setDisable(busy || unavailable);
        download.setDisable(busy || unavailable);
        delete.setDisable(busy || selected == null);
    }

    private static VBox pair(String title, Label value) {
        value.setWrapText(true);
        VBox pair = new VBox(3, label(title, "meta"), value);
        pair.setMinWidth(0);
        return pair;
    }

    private void deliver(Path target) {
        Report report = selected();
        if (report == null) return;
        message.setVisible(false);
        call.run(() -> ReviewFiles.deliver(api.exportReport(report.id()), report.filename(), target), result -> {
            if (result.success()) {
                message.setText(result.message());
                message.getStyleClass().setAll("label", "meta", "muted");
                message.setVisible(true);
            } else showError(result.message());
        });
    }

    private void delete() {
        Report report = selected();
        if (report == null) return;
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, "Удалить отчёт «" + report.title() + "»?",
                ButtonType.OK, ButtonType.CANCEL);
        dialog.setTitle("Удаление отчёта");
        dialog.setHeaderText(null);
        if (Dialogs.attach(dialog, root).showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        message.setVisible(false);
        call.run(() -> api.deleteReport(report.id()), result -> {
            if (result.success()) refresh(null);
            else showError(result.message());
        });
    }

    private Report selected() { return table.getSelectionModel().getSelectedItem(); }

    private void setBusy(boolean busy) {
        this.busy = busy;
        state.busy(busy);
        create.setDisable(busy);
        updateDetails();
    }

    private void showError(String text) {
        message.setText(text);
        message.getStyleClass().setAll("label", "meta", "error-text");
        message.setVisible(true);
        state.error();
    }

    private String sourceName(Report report) {
        return documents.stream().filter(doc -> doc.storageKey().equals(report.source()))
                .map(DocumentInfo::filename).findFirst().orElseGet(() -> display(report.source()));
    }

    private static Label status(Report report) {
        return switch (report.status()) {
            case "PROCESSING" -> statusLabel("В обработке", "warning");
            case "FAILED" -> statusLabel("Ошибка", "error");
            case "READY" -> statusLabel("Готов", "success");
            default -> statusLabel("—", "neutral");
        };
    }

    private static List<Report> parse(String json) {
        JsonNode tree = new ObjectMapper().readTree(json);
        if (!tree.isArray()) throw new IllegalArgumentException("Список отчётов имеет неверный формат.");
        List<Report> reports = new java.util.ArrayList<>();
        for (JsonNode node : tree) {
            reports.add(new Report(node.path("id").asLong(), node.path("title").asString("Отчёт"),
                    node.path("sourceStorageKey").asString(""), node.path("createdAt").asString(""),
                    node.path("status").asString("READY"), node.path("extension").asString("").equals("txt") ? "txt" : "pdf"));
        }
        return reports;
    }
}
