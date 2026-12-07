package org.coursework.client.ui.reports;

import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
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
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.document.ReportInfo;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.PageState;
import org.coursework.client.ui.common.ReviewFiles;
import org.coursework.client.ui.common.StatusLabel;

import static org.coursework.client.ui.common.ReviewUi.*;

public final class ReportsView {
    private final VBox root = new VBox(16);
    private final PageState state = new PageState();
    private final ObservableList<ReportInfo> all = FXCollections.observableArrayList();
    private final FilteredList<ReportInfo> filtered = new FilteredList<>(all);
    private final TableView<ReportInfo> table = new TableView<>(filtered);
    private final TextField search = search("Поиск по отчётам");
    private final Button create = button("Сформировать отчёт", "primary");
    private final Button open = button("Открыть", "secondary");
    private final Button download = button("Скачать", "secondary");
    private final Button delete = button("Удалить", "danger");
    private final VBox details = new VBox(10);
    private final StatusLabel message = new StatusLabel();
    private final ObservableList<DocumentInfo> documents;
    private boolean busy;

    public ReportsView(ObservableList<DocumentInfo> documents) {
        this.documents = documents;
        root.getStyleClass().add("page");
        table(table, "Отчётов пока нет. Сформируйте первый отчёт.");
        table.getColumns().setAll(List.of(
                column("Название", 320, report -> new Label(report.title())),
                column("Документ", 280, report -> new Label(sourceName(report))),
                column("Дата", 145, report -> label(date(report.createdAt()), "mono")),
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
        root.getChildren().setAll(row(searchBox(search), spacer(), create), table, details, message);
        updateDetails();
    }

    public Parent root() { return root; }
    public PageState state() { return state; }

    private void filter() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        filtered.setPredicate(report -> report.title().toLowerCase(Locale.ROOT).contains(query)
                || sourceName(report).toLowerCase(Locale.ROOT).contains(query));
    }

    void onCreate(Consumer<DocumentInfo> action) {
        create.setOnAction(event -> chooseSource(action));
    }

    void onDeliver(Consumer<Path> action) {
        open.setOnAction(event -> action.accept(null));
        download.setOnAction(event -> {
            ReportInfo report = selected();
            if (report == null) return;
            Path target = ReviewFiles.choose(root, "Скачать отчёт", report.filename());
            if (target != null) action.accept(target);
        });
    }

    void onDelete(Consumer<ReportInfo> action) {
        delete.setOnAction(event -> confirmDelete(action));
    }

    void clearSearch() { search.clear(); }
    void clearFeedback() { message.setText(""); }
    void showInfo(String text) { message.showInfo(text); }

    private void chooseSource(Consumer<DocumentInfo> action) {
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
        Dialogs.attach(dialog, root).showAndWait().ifPresent(action);
    }

    void setReports(List<ReportInfo> reports, Long key) {
        all.setAll(reports);
        filtered.stream().filter(report -> Objects.equals(key, report.id())).findFirst()
                .ifPresent(table.getSelectionModel()::select);
        if (selected() == null && key == null && !filtered.isEmpty()) table.getSelectionModel().selectFirst();
        String month = YearMonth.now().toString();
        long count = all.stream().filter(report -> report.createdAt().startsWith(month)).count();
        state.summary("Отчётов: " + all.size() + ", За месяц: " + count);
        updateDetails();
    }

    private void updateDetails() {
        ReportInfo selected = selected();
        if (selected == null) {
            details.getChildren().setAll(label("Выберите отчёт, чтобы увидеть детали", "muted"));
        } else {
            HBox data = row(pair("Название", label(selected.title())),
                    pair("Документ", label(sourceName(selected))),
                    pair("Дата", label(date(selected.createdAt()), "mono")), pair("Статус", status(selected)));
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

    private void confirmDelete(Consumer<ReportInfo> action) {
        ReportInfo report = selected();
        if (report == null) return;
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, "Удалить отчёт «" + report.title() + "»?",
                ButtonType.OK, ButtonType.CANCEL);
        dialog.setTitle("Удаление отчёта");
        dialog.setHeaderText(null);
        if (Dialogs.attach(dialog, root).showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        action.accept(report);
    }

    ReportInfo selected() { return table.getSelectionModel().getSelectedItem(); }

    void setBusy(boolean busy) {
        this.busy = busy;
        state.busy(busy);
        create.setDisable(busy);
        updateDetails();
    }

    void showError(String text) {
        message.showError(text);
        state.error();
    }

    private String sourceName(ReportInfo report) {
        return documents.stream().filter(doc -> doc.storageKey().equals(report.sourceStorageKey()))
                .map(DocumentInfo::filename).findFirst().orElseGet(() -> display(report.sourceStorageKey()));
    }

    private static Label status(ReportInfo report) {
        return switch (report.status()) {
            case "PROCESSING" -> statusLabel("В обработке", "warning");
            case "FAILED" -> statusLabel("Ошибка", "error");
            case "READY" -> statusLabel("Готов", "success");
            default -> statusLabel("—", "neutral");
        };
    }
}
