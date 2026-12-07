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
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.coursework.client.audit.RemoteAuditApi;
import org.coursework.client.audit.RemoteAuditApi.Entry;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.common.PageState;
import org.coursework.client.ui.common.StatusLabel;
import org.coursework.client.ui.navigation.Navigator;

import static org.coursework.client.ui.common.ReviewUi.*;

public final class AuditLogView {
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final VBox root = new VBox(16);
    private final PageState state = new PageState();
    private final ObservableList<Entry> entries = FXCollections.observableArrayList();
    private final FilteredList<Entry> filtered = new FilteredList<>(entries);
    private final TableView<Entry> table = new TableView<>(filtered);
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
                column("Время", 175, entry -> cell(localTime(entry.createdAt()), "mono")),
                column("Пользователь", 155, entry -> cell(entry.username())),
                column("Операция", 180, entry -> cell(entry.operation(), "mono")),
                column("Объект", 185, entry -> cell(entry.target())),
                column("Статус", 100, entry -> entry.success() ? statusLabel("Успех", "success") : statusLabel("Ошибка", "error")),
                column("Сообщение", 260, entry -> cell(entry.message()))));
        VBox.setVgrow(table, Priority.ALWAYS);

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
        root.getChildren().setAll(row(searchBox(search), spacer(), refresh), table, feedback);
        root.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null) refresh.fire();
        });
        updateSummary();
    }

    public Parent root() { return root; }
    public PageState state() { return state; }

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
        if (value == null || value.isBlank()) return "—";
        try {
            return DATE_TIME.format(Instant.parse(value));
        } catch (DateTimeParseException e) {
            return value;
        }
    }

    private static Label cell(String value, String... classes) {
        Label cell = label(display(value), classes);
        cell.setMinWidth(0);
        if (value != null && !value.isBlank()) cell.setTooltip(new Tooltip(value));
        return cell;
    }
}
