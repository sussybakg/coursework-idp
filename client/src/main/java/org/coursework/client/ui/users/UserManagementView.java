package org.coursework.client.ui.users;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.PageState;
import org.coursework.client.user.UserInfo;
import org.coursework.client.user.UserRole;

import static org.coursework.client.ui.common.ReviewUi.*;

public class UserManagementView {
    public record NewUser(String username, String password, String role) {}
    public record UserChange(String username, String role, String password) {}

    private final ObservableList<UserInfo> users = FXCollections.observableArrayList();
    private final FilteredList<UserInfo> filtered = new FilteredList<>(users);
    private final TableView<UserInfo> table = new TableView<>(filtered);
    private final Button add = button("Добавить", "primary");
    private final Label feedback = label("", "meta");
    private final VBox root = new VBox(16);
    private final PageState state = new PageState();
    private Runnable edit = () -> {};
    private Runnable reset = () -> {};
    private Runnable delete = () -> {};
    private Runnable refresh = () -> {};
    private boolean busy;
    private final boolean canManageAdmins;

    public UserManagementView() { this(true); }

    public UserManagementView(boolean canManageAdmins) {
        this.canManageAdmins = canManageAdmins;
        root.getStyleClass().add("page");
        table(table, "Пользователей пока нет.");
        table.getColumns().setAll(List.of(
                column("Пользователь", 280, user -> label(user.username(), "username")),
                column("Роль", 290, user -> new Label(user.roleLabel())),
                column("Статус", 150, UserManagementView::status),
                column("Последний вход", 220, user -> label(lastLogin(user.lastLogin())))));
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setRowFactory(ignored -> new TableRow<>() {
            @Override
            protected void updateItem(UserInfo user, boolean empty) {
                super.updateItem(user, empty);
                setContextMenu(empty || user == null ? null : menu(user));
            }
        });
        ContextMenu tableMenu = new ContextMenu(new MenuItem("Обновить"));
        tableMenu.getItems().get(0).setOnAction(event -> { if (!busy) refresh.run(); });
        table.setContextMenu(tableMenu);
        TextField search = search("Поиск по пользователям");
        search.textProperty().addListener((obs, previous, current) -> {
            String query = current.strip().toLowerCase(Locale.ROOT);
            filtered.setPredicate(user -> user.username().toLowerCase(Locale.ROOT).contains(query));
        });
        feedback.setVisible(false);
        feedback.managedProperty().bind(feedback.visibleProperty());
        feedback.setWrapText(true);
        root.getChildren().setAll(row(searchBox(search), spacer(), add), table, feedback);
        updateSummary();
    }

    private ContextMenu menu(UserInfo user) {
        MenuItem editItem = new MenuItem("Редактировать");
        MenuItem resetItem = new MenuItem("Сбросить пароль");
        MenuItem deleteItem = new MenuItem("Удалить");
        deleteItem.getStyleClass().add("danger-menu-item");
        boolean protectedAdmin = !canManageAdmins && "ADMIN".equals(user.role());
        editItem.setDisable(protectedAdmin);
        resetItem.setDisable(protectedAdmin);
        deleteItem.setDisable(protectedAdmin);
        editItem.setOnAction(event -> rowAction(user, edit));
        resetItem.setOnAction(event -> rowAction(user, reset));
        deleteItem.setOnAction(event -> rowAction(user, delete));
        ContextMenu menu = new ContextMenu(editItem, resetItem, deleteItem);
        menu.getStyleClass().add("review-menu");
        return menu;
    }

    private void rowAction(UserInfo user, Runnable command) {
        if (busy) return;
        table.getSelectionModel().select(user);
        command.run();
    }

    public Parent root() { return root; }
    public PageState state() { return state; }
    public void onAdd(Runnable work) { add.setOnAction(event -> work.run()); }
    public void onEdit(Runnable work) { edit = work; }
    public void onReset(Runnable work) { reset = work; }
    public void onDelete(Runnable work) { delete = work; }
    public void onRefresh(Runnable work) { refresh = work; }

    public void setUsers(List<UserInfo> items) {
        long id = selectedUser().map(UserInfo::id).orElse(-1L);
        users.setAll(items);
        filtered.stream().filter(user -> user.id() == id).findFirst().ifPresent(table.getSelectionModel()::select);
        updateSummary();
    }

    public Optional<UserInfo> selectedUser() {
        return Optional.ofNullable(table.getSelectionModel().getSelectedItem());
    }

    private void updateSummary() {
        long count = users.stream().filter(user -> Boolean.TRUE.equals(user.active())).count();
        boolean unknown = users.stream().anyMatch(user -> user.active() == null);
        state.summary("Пользователей: " + users.size() + ", Активных: " + (unknown ? "-" : count));
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        add.setDisable(busy);
        state.busy(busy);
    }

    public Optional<NewUser> promptNewUser() {
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        ComboBox<String> role = roleBox("USER");
        Dialog<NewUser> dialog = dialog("Новый пользователь", "Создать",
                form(new String[] { "Логин", "Пароль", "Роль" }, username, password, role));
        dialog.setResultConverter(button -> button == ButtonType.OK
                ? new NewUser(username.getText().trim(), password.getText(), UserRole.codeOf(role.getValue())) : null);
        return dialog.showAndWait();
    }

    public Optional<UserChange> promptEdit(UserInfo user) {
        TextField username = new TextField(user.username());
        ComboBox<String> role = roleBox(user.role());
        PasswordField password = new PasswordField();
        password.setPromptText("Оставьте пустым, чтобы не менять");
        Dialog<UserChange> dialog = dialog("Изменение пользователя", "Сохранить",
                form(new String[] { "Логин", "Роль", "Новый пароль" }, username, role, password));
        dialog.setResultConverter(button -> button == ButtonType.OK
                ? new UserChange(username.getText().trim(), UserRole.codeOf(role.getValue()), password.getText()) : null);
        return dialog.showAndWait();
    }

    public Optional<String> promptReset(String user) {
        PasswordField password = new PasswordField();
        password.setPromptText("Новый пароль");
        Dialog<String> dialog = dialog("Сбросить пароль: " + user, "Сохранить",
                form(new String[] { "Новый пароль" }, password));
        Button submit = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        submit.disableProperty().bind(password.textProperty().isEmpty());
        dialog.setResultConverter(button -> button == ButtonType.OK ? password.getText() : null);
        return dialog.showAndWait();
    }

    public boolean confirmDelete(String username) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить пользователя «" + username + "»?", ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Удаление пользователя");
        alert.setHeaderText(null);
        return Dialogs.attach(alert, root).showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    public void showInfo(String message) { feedback(message, false); }
    public void showError(String message) { feedback(message, true); }

    private void feedback(String message, boolean error) {
        feedback.setText(message);
        feedback.getStyleClass().setAll("label", "meta", error ? "error-text" : "muted");
        feedback.setVisible(true);
        if (error) state.error();
        else state.ready();
    }

    private static Label status(UserInfo user) {
        if (user.active() == null) return statusLabel("-", "neutral");
        return user.active() ? statusLabel("В сети", "success") : statusLabel("Не в сети", "neutral");
    }

    private ComboBox<String> roleBox(String selectedCode) {
        ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList(
                UserRole.CODES.stream().filter(code -> canManageAdmins || !"ADMIN".equals(code)).map(UserRole::labelOf).toList()));
        box.setValue(UserRole.labelOf(selectedCode));
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static String lastLogin(String value) {
        if (value == null || value.isBlank()) return "-";
        try {
            return java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                    .withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.parse(value));
        } catch (java.time.format.DateTimeParseException ignored) {
            return dateTime(value);
        }
    }

    private static GridPane form(String[] captions, Node... fields) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        for (int i = 0; i < fields.length; i++) {
            grid.add(label(captions[i], "meta"), 0, i);
            grid.add(fields[i], 1, i);
            GridPane.setHgrow(fields[i], Priority.ALWAYS);
        }
        grid.setMinWidth(360);
        return grid;
    }

    private <T> Dialog<T> dialog(String title, String okText, Parent content) {
        Dialog<T> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText(okText);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Отмена");
        return Dialogs.attach(dialog, root);
    }
}
