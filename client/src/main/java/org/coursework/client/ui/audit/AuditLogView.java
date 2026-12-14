package org.coursework.client.ui.audit;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.coursework.client.audit.RemoteAuditApi;
import org.coursework.model.dto.audit.AuditLogDTO;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.PageState;
import org.coursework.client.ui.common.StatusLabel;
import org.coursework.client.ui.navigation.Navigator;

import static org.coursework.client.ui.common.ReviewUi.*;

public final class AuditLogView {
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final VBox root = new VBox(16);
    private final PageState state = new PageState();
    private final ObservableList<AuditLogDTO> entries = FXCollections.observableArrayList();
    private final FilteredList<AuditLogDTO> filtered = new FilteredList<>(entries);
    private final TableView<AuditLogDTO> table = new TableView<>(filtered);
    private final Button refresh = button("Обновить", "secondary");
    private final StatusLabel feedback = new StatusLabel();

    public AuditLogView(RemoteAuditApi api, BackgroundExecutor executor, Navigator navigator) {
        NetworkCall call = new NetworkCall(executor, navigator, busy -> {
            refresh.setDisable(busy);
            state.busy(busy);
        }, this::showError);

        root.getStyleClass().add("page");
        table(table, "Записей в журнале нет.");
        table.getColumns().setAll(List.of(
                column("Время", 175, entry -> cell(localTime(entry.createdAt()))),
                column("Пользователь", 155, entry -> cell(entry.username())),
                column("Операция", 180, entry -> cell(entry.operation())),
                column("Объект", 185, entry -> cell(entry.target())),
                column("Статус", 100, AuditLogView::status),
                column("Сообщение", 260, entry -> cell(entry.message()))));
        table.setRowFactory(ignored -> {
            TableRow<AuditLogDTO> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !row.isEmpty()) {
                    showEntry(row.getItem());
                    event.consume();
                }
            });
            return row;
        });
        table.setOnKeyPressed(event -> {
            AuditLogDTO selected = table.getSelectionModel().getSelectedItem();
            if (event.getCode() == KeyCode.ENTER && selected != null) {
                showEntry(selected);
                event.consume();
            }
        });
        VBox.setVgrow(table, Priority.ALWAYS);

        Button open = button("Открыть событие", "secondary");
        open.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        open.setOnAction(event -> showEntry(table.getSelectionModel().getSelectedItem()));
        TextField search = search("Поиск по журналу");
        search.textProperty().addListener((obs, previous, current) -> {
            String query = current.strip().toLowerCase(Locale.ROOT);
            filtered.setPredicate(entry -> query.isEmpty() || contains(entry.username(), query)
                    || contains(entry.operation(), query) || contains(entry.target(), query)
                    || contains(entry.message(), query));
            table.setPlaceholder(placeholder(query.isEmpty() ? "Записей в журнале нет." : "По этому запросу ничего не найдено."));
            updateSummary();
        });

        refresh.setOnAction(event -> {
            feedback.setText("");
            call.run(api::recent, result -> {
                if (result.error() != null) {
                    showError(result.error());
                    return;
                }
                entries.setAll(result.entries());
                updateSummary();
            });
        });
        root.getChildren().setAll(row(searchBox(search), spacer(), open, refresh), table, feedback);
        root.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null) refresh.fire();
        });
        updateSummary();
    }

    public Parent root() { return root; }
    public PageState state() { return state; }

    private void showEntry(AuditLogDTO entry) {
        GridPane properties = new GridPane();
        properties.getStyleClass().add("metadata");
        properties.addRow(0, label("Время", "meta"), detailValue(localTime(entry.createdAt())));
        properties.addRow(1, label("Пользователь", "meta"), detailValue(entry.username()));
        properties.addRow(2, label("Операция", "meta"), detailValue(entry.operation()));
        properties.addRow(3, label("Объект", "meta"), detailValue(entry.target()));
        properties.addRow(4, label("Статус", "meta"), status(entry));

        TextArea message = new TextArea(display(entry.message()));
        message.setEditable(false);
        message.setWrapText(true);
        message.setPrefRowCount(6);
        Label caption = label("Сообщение", "meta");
        caption.setLabelFor(message);
        VBox content = new VBox(10, properties, caption, message);
        VBox.setVgrow(message, Priority.ALWAYS);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Событие №" + entry.id());
        dialog.setResizable(true);
        dialog.getDialogPane().setPrefWidth(650);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Dialogs.attach(dialog, root).showAndWait();
    }

    private static Label detailValue(String value) {
        Label label = label(display(value));
        label.setWrapText(true);
        GridPane.setHgrow(label, Priority.ALWAYS);
        return label;
    }

    private static Label status(AuditLogDTO entry) {
        return entry.success() ? statusLabel("Успех", "success") : statusLabel("Ошибка", "error");
    }

    private void showError(String message) {
        feedback.showError(message);
        state.error();
    }

    private void updateSummary() {
        String suffix = filtered.size() == entries.size() ? "" : " из " + entries.size();
        state.summary("Записей: " + filtered.size() + suffix);
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private static String localTime(String value) {
        if (value == null || value.isBlank()) return "-";
        try {
            return DATE_TIME.format(Instant.parse(value));
        } catch (DateTimeParseException e) {
            return value;
        }
    }

    private static Label cell(String value) {
        Label cell = label(display(value));
        cell.setMinWidth(0);
        if (value != null && !value.isBlank()) cell.setTooltip(new Tooltip(value));
        return cell;
    }
}
