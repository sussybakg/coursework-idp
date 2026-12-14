package org.coursework.client.ui.settings;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.PageState;

import static org.coursework.client.ui.common.ReviewUi.*;

public final class SettingsView {
    private final EnvFile file;
    private final VBox root = new VBox(16);
    private final PageState state = new PageState();
    private final ObservableList<EnvEntry> entries = FXCollections.observableArrayList();
    private final TableView<EnvEntry> table = new TableView<>(entries);
    private final Button save = button("Сохранить", "primary");
    private final Button cancel = button("Отменить", "secondary");
    private final Button ocrSettings = button("Параметры OCR", "secondary");
    private final Label missing = label("", "meta", "warning-text");
    private final HBox confirmation = row();
    private final HBox banner = row();
    private int originalCount;
    private int edited;
    private boolean error;
    private boolean validating;
    private int invalidKeys;
    private boolean loaded;

    public SettingsView(Path path) { this(path, true); }

    public SettingsView(Path path, boolean canManageOcr) {
        ocrSettings.setVisible(canManageOcr);
        ocrSettings.managedProperty().bind(ocrSettings.visibleProperty());
        file = new EnvFile(path.toAbsolutePath().normalize());
        root.getStyleClass().add("page");
        Button reference = button("Справочник переменных", "secondary");
        reference.setOnAction(event -> showReference());
        HBox toolbar = row(label("Настройки", "heading"), spacer(), ocrSettings, reference, save, cancel);

        table(table, "Переменных пока нет. Добавьте первую.");
        table.setFixedCellSize(-1);
        table.getStyleClass().add("env-table");
        table.setRowFactory(ignored -> new TableRow<>() {
            @Override
            protected void updateItem(EnvEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                sizeRow(this);
            }
        });
        TableColumn<EnvEntry, EnvEntry> key = column("KEY", 270, entry -> null);
        key.setMinWidth(190);
        key.setCellFactory(ignored -> new EntryCell(true));
        TableColumn<EnvEntry, EnvEntry> value = column("VALUE", 510, entry -> null);
        value.setCellFactory(ignored -> new EntryCell(false));
        table.getColumns().setAll(List.of(key, value));
        VBox.setVgrow(table, Priority.ALWAYS);

        Button add = button("Добавить переменную", "secondary");
        add.getStyleClass().add("add-variable");
        add.setGraphic(icon(PLUS, 16, "#2563EB"));
        add.setOnAction(event -> add());
        Label pathLabel = label(file.path().toString(), "meta");
        pathLabel.setWrapText(true);
        HBox pathRow = row(label("Файл", "meta"), pathLabel);
        VBox footer = new VBox(5, pathRow, missing, confirmation);
        missing.managedProperty().bind(missing.visibleProperty());
        banner.managedProperty().bind(banner.visibleProperty());
        confirmation.managedProperty().bind(confirmation.visibleProperty());
        confirmation.getStyleClass().add("inline-warning");
        banner.getStyleClass().add("inline-error");
        root.getChildren().setAll(toolbar, banner, table, add, footer);

        save.setOnAction(event -> save());
        cancel.setOnAction(event -> ask("Отменить изменения?", "Да", "Нет", this::reload));
        root.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null && !loaded && !error) reload();
        });
        add.disableProperty().bind(table.disableProperty());
    }

    private void showReference() {
        TableView<EnvReference.Variable> variables = new TableView<>();
        table(variables, "Нет переменных.");
        variables.getColumns().setAll(List.of(
                column("Переменная", 255, variable -> referenceCell(variable.name())),
                column("По умолчанию", 230, variable -> referenceCell(variable.defaultValue())),
                column("Назначение", 365, variable -> referenceCell(variable.description()))));
        variables.getItems().setAll(EnvReference.VARIABLES);
        variables.setPrefSize(875, 460);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Справочник переменных окружения");
        dialog.setHeaderText("Значения из файла читаются при запуске. Настройки OCR, сохранённые на сервере, имеют приоритет.");
        dialog.getDialogPane().setContent(variables);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        Dialogs.attach(dialog, root).showAndWait();
    }

    private static Label referenceCell(String text) {
        Label cell = label(text);
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.setTooltip(new Tooltip(text));
        return cell;
    }

    public Parent root() { return root; }
    public PageState state() { return state; }
    public void onOcrSettings(Runnable action) { ocrSettings.setOnAction(event -> action.run()); }
    public boolean isDirty() { return edited > 0; }

    public void handleShortcut(KeyEvent event) {
        if (event.isShortcutDown() && event.getCode() == KeyCode.S && isDirty()) {
            save();
            event.consume();
        }
    }

    public void confirmLeave(Runnable leave) {
        ask("Есть несохранённые изменения. Черновик останется в этой вкладке.",
                "Перейти", "Остаться", () -> {
                    table.refresh();
                    leave.run();
                });
    }

    private void ask(String message, String yes, String no, Runnable action) {
        Button accept = button(yes, "secondary");
        Button stay = button(no, "ghost");
        accept.setOnAction(event -> { confirmation.setVisible(false); action.run(); });
        stay.setOnAction(event -> confirmation.setVisible(false));
        confirmation.getChildren().setAll(label(message, "meta", "warning-text"), spacer(), accept, stay);
        confirmation.setVisible(true);
        stay.requestFocus();
    }

    private void add() {
        EnvEntry fresh = new EnvEntry(null);
        entries.add(fresh);
        changed();
        table.getSelectionModel().select(fresh);
        table.scrollTo(fresh);
        Platform.runLater(() -> {
            table.applyCss();
            table.layout();
            table.lookupAll(".env-key").stream()
                    .filter(node -> node.getUserData() == fresh)
                    .findFirst().ifPresent(Node::requestFocus);
        });
    }

    private Node removeAction(EnvEntry entry) {
        Button trash = button("", "icon-button");
        trash.getStyleClass().add("trash-button");
        trash.setGraphic(icon(TRASH, 16, "#DC2626"));
        trash.setAccessibleText("Удалить переменную");
        HBox action = row(trash);
        Button yes = button("Да", "ghost");
        Button no = button("Нет", "ghost");
        PauseTransition timeout = new PauseTransition(Duration.seconds(2));
        Runnable reset = () -> action.getChildren().setAll(trash);
        timeout.setOnFinished(event -> reset.run());
        Runnable remove = () -> {
            timeout.stop();
            entries.remove(entry);
            changed();
        };
        yes.setOnAction(event -> remove.run());
        no.setOnAction(event -> { timeout.stop(); reset.run(); });
        trash.setOnAction(event -> {
            if (entry.source() == null) {
                remove.run();
            } else {
                action.getChildren().setAll(label("Удалить?", "meta", "error-text"), yes, no);
                no.requestFocus();
                timeout.playFromStart();
            }
        });
        return action;
    }

    private void reload() {
        confirmation.setVisible(false);
        try {
            apply(file.load());
        } catch (IOException | SecurityException ex) {
            failure("Не удалось прочитать .env. Проверьте права доступа и кодировку UTF-8.", this::reload);
        }
    }

    private void apply(List<EnvFile.Line> lines) {
        entries.setAll(lines.stream().filter(EnvFile.Line::visible).map(EnvEntry::new).toList());
        originalCount = entries.size();
        loaded = true;
        error = false;
        validating = false;
        invalidKeys = 0;
        table.setDisable(false);
        banner.setVisible(false);
        missing.setText("Файл .env не найден. Будет создан при сохранении.");
        missing.setVisible(!file.exists());
        changed();
    }

    private void save() {
        confirmation.setVisible(false);
        if (!loaded || !isDirty()) return;
        validating = true;
        changed();
        if (invalidKeys > 0) {
            banner.setVisible(false);
            table.refresh();
            entries.stream().filter(entry -> !entry.error().isEmpty()).findFirst().ifPresent(table::scrollTo);
            return;
        }
        try {
            apply(file.save(List.copyOf(entries)));
        } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
            failure("Файловая система не поддерживает атомарную запись.", this::save);
        } catch (IOException | SecurityException ex) {
            String message = ex.getMessage();
            failure(message != null && message.startsWith("Файл изменился") ? message
                    : "Не удалось записать .env. Проверьте права доступа и доступность файла.", this::save);
        }
    }

    private void validateKeys() {
        HashMap<String, Integer> counts = new HashMap<>();
        entries.stream().filter(entry -> !entry.isOpaque()).forEach(entry -> counts.merge(entry.key(), 1, Integer::sum));
        invalidKeys = 0;
        for (EnvEntry entry : entries) {
            if (entry.isOpaque()) continue;
            String message = "";
            if (entry.key().isEmpty()) message = "Введите KEY.";
            else if (!EnvFile.KEY.matcher(entry.key()).matches()) message = "Допустимы A–Z, цифры и _. Начните с буквы или _.";
            else if (counts.get(entry.key()) > 1) message = "KEY должен быть уникальным.";
            entry.error(message);
            if (!message.isEmpty()) invalidKeys++;
        }
        for (Node node : table.lookupAll(".table-cell")) {
            if (node instanceof EntryCell cell && cell.keyCell) cell.refreshError();
        }
        for (Node node : table.lookupAll(".table-row-cell")) {
            if (node instanceof TableRow<?> row) sizeRow(row);
        }
    }

    private static void sizeRow(TableRow<?> row) {
        double height = row.getItem() instanceof EnvEntry entry && !entry.error().isEmpty() ? 68 : 36;
        row.setPrefHeight(height);
        row.setMinHeight(height);
        row.setMaxHeight(height);
    }

    private void failure(String message, Runnable retry) {
        Button repeat = button("Повторить", "secondary");
        repeat.setOnAction(event -> retry.run());
        Label explanation = label(message, "meta", "error-text");
        explanation.setWrapText(true);
        banner.getChildren().setAll(icon(ALERT, 16, "#DC2626"), explanation, spacer(), repeat);
        banner.setVisible(true);
        table.setDisable(!loaded);
        error = true;
        changed();
    }

    private void changed() {
        if (validating) validateKeys();
        long retained = entries.stream().filter(entry -> entry.source() != null).count();
        edited = (int) (originalCount - retained + entries.stream().filter(EnvEntry::isChanged).count());
        long pairs = entries.stream().filter(entry -> !entry.isOpaque()).count();
        boolean failed = error || invalidKeys > 0;
        String text = invalidKeys > 0 ? "Ошибка: исправьте поля (" + invalidKeys + ")"
                : error ? "Ошибка" : isDirty() ? "Не сохранено" : "Сохранено";
        String tone = failed ? "error" : isDirty() ? "warning" : "success";
        state.summary("Переменных: " + pairs + ", Изменено: " + edited);
        state.status(text, tone);
        save.setDisable(!loaded || !isDirty());
        cancel.setDisable(!isDirty());
    }

    private final class EntryCell extends TableCell<EnvEntry, EnvEntry> {
        private final boolean keyCell;
        private EnvEntry entry;
        private HBox fields;
        private Node remove;
        private TextField field;
        private Label validation;
        private boolean revealed;
        private String beforeFocus;

        EntryCell(boolean keyCell) { this.keyCell = keyCell; }

        @Override
        protected void updateItem(EnvEntry item, boolean empty) {
            super.updateItem(item, empty);
            entry = item;
            validation = null;
            revealed = false;
            if (empty || item == null) {
                setGraphic(null);
            } else if (keyCell) {
                if (item.isOpaque()) setGraphic(statusLabel("Нераспознанная строка", "warning"));
                else createKey(item);
            } else {
                remove = removeAction(item);
                fields = row();
                if (item.isOpaque()) {
                    fields.getChildren().setAll(spacer(), remove);
                    setGraphic(fields);
                } else {
                    renderValue(item, false);
                }
            }
        }

        private void createKey(EnvEntry item) {
            field = editor(item, true, false);
            field.getStyleClass().add("env-key");
            field.setUserData(item);
            validation = label(item.error(), "meta", "error-text");
            validation.setWrapText(true);
            validation.managedProperty().bind(validation.visibleProperty());
            refreshError();
            field.textProperty().addListener((obs, previous, current) -> {
                // Replace a mounted value editor immediately if its key becomes a secret.
                for (Node node : table.lookupAll(".table-cell")) {
                    if (node instanceof EntryCell cell && !cell.keyCell && cell.entry == item) {
                        boolean masked = cell.field instanceof PasswordField;
                        if (masked != item.isSecret() && !cell.revealed) cell.renderValue(item, false);
                    }
                }
            });
            VBox editor = new VBox(2, field, validation);
            editor.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
            setGraphic(editor);
        }

        private void refreshError() {
            if (validation == null || entry == null) return;
            validation.setText(entry.error());
            validation.setVisible(!entry.error().isEmpty());
            field.getStyleClass().remove("invalid");
            if (!entry.error().isEmpty()) field.getStyleClass().add("invalid");
        }

        private void renderValue(EnvEntry item, boolean focus) {
            field = editor(item, false, item.isSecret() && !revealed);
            HBox.setHgrow(field, Priority.ALWAYS);
            fields.getChildren().setAll(field);
            if (item.isSecret()) {
                Button visibility = button("", "icon-button");
                visibility.setGraphic(icon(revealed ? EYE_OFF : EYE, 16, "#78716C"));
                visibility.setAccessibleText(revealed ? "Скрыть значение" : "Показать значение");
                visibility.setOnAction(event -> {
                    revealed = !revealed;
                    renderValue(item, true);
                });
                fields.getChildren().add(visibility);
            }
            fields.getChildren().add(remove);
            setGraphic(fields);
            if (focus) field.requestFocus();
        }

        private TextField editor(EnvEntry item, boolean isKey, boolean masked) {
            String original = isKey ? item.key() : item.value();
            // Represent actual newlines with escapes so a single-line field can edit them.
            TextField input = masked ? new PasswordField() : new TextField();
            input.getStyleClass().add("env-field");
            input.setAccessibleText(isKey ? "Имя переменной" : "Значение переменной");
            input.setMaxWidth(Double.MAX_VALUE);
            input.setText(isKey ? original : displayValue(original));
            input.focusedProperty().addListener((obs, old, focused) -> {
                if (focused) beforeFocus = input.getText();
            });
            input.textProperty().addListener((obs, old, current) -> {
                if (isKey) item.key(current);
                else item.value(parseValue(current));
                changed();
            });
            input.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ESCAPE && beforeFocus != null) {
                    input.setText(beforeFocus);
                    event.consume();
                }
            });
            return input;
        }
    }

    private static String displayValue(String value) {
        return value.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private static String parseValue(String value) {
        StringBuilder parsed = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current == '\\' && i + 1 < value.length()) {
                char next = value.charAt(i + 1);
                switch (next) {
                    case 'n' -> { parsed.append('\n'); i++; continue; }
                    case 'r' -> { parsed.append('\r'); i++; continue; }
                    case 't' -> { parsed.append('\t'); i++; continue; }
                    case '\\' -> { parsed.append('\\'); i++; continue; }
                    default -> { }
                }
            }
            parsed.append(current);
        }
        return parsed.toString();
    }
}
