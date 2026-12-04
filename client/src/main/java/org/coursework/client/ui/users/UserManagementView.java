package org.coursework.client.ui.users;

import java.util.List;
import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.StatusLabel;
import org.coursework.client.ui.common.Toolbars;
import org.coursework.client.user.UserInfo;
import org.coursework.client.user.UserRole;

public class UserManagementView {
    public record NewUser(String username, String password, String role) {}

    public record UserChange(String username, String role, String password) {}

    private final TableView<UserInfo> table = new TableView<>();
    private final Button addButton = new Button("Добавить…");
    private final Button editButton = new Button("Изменить…");
    private final Button deleteButton = new Button("Удалить");
    private final Button refreshButton = new Button("Обновить");
    private final StatusLabel statusLabel = new StatusLabel();
    private final BorderPane root = new BorderPane();

    public UserManagementView() {
        TableColumn<UserInfo, String> usernameColumn = new TableColumn<>("Логин");
        usernameColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().username()));
        usernameColumn.setMinWidth(160);
        TableColumn<UserInfo, String> roleColumn = new TableColumn<>("Роль");
        roleColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().roleLabel()));
        roleColumn.setMinWidth(200);
        table.getColumns().add(usernameColumn);
        table.getColumns().add(roleColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Нет пользователей"));
        VBox.setVgrow(table, Priority.ALWAYS);

        addButton.getStyleClass().add("accent");
        deleteButton.getStyleClass().addAll("button-outlined", "danger");
        editButton.setDisable(true);
        deleteButton.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            editButton.setDisable(selected == null);
            deleteButton.setDisable(selected == null);
        });

        for (Button button : List.of(addButton, editButton, deleteButton)) {
            button.setMinWidth(Toolbars.ACTION_BUTTON_WIDTH);
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Node toolbar = Toolbars.wrap(new HBox(8, addButton, editButton, deleteButton, Toolbars.vertical(), spacer, Toolbars.vertical(), refreshButton));

        statusLabel.setMaxWidth(Double.MAX_VALUE);
        VBox content = new VBox(8, table, statusLabel);
        content.setPadding(new Insets(12, 16, 12, 16));
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setTop(toolbar);
        root.setCenter(content);
    }

    public Parent root() { return root; }

    public void onAdd(Runnable handler) { addButton.setOnAction(e -> handler.run()); }

    public void onEdit(Runnable handler) { editButton.setOnAction(e -> handler.run()); }

    public void onDelete(Runnable handler) { deleteButton.setOnAction(e -> handler.run()); }

    public void onRefresh(Runnable handler) { refreshButton.setOnAction(e -> handler.run()); }

    public void setUsers(List<UserInfo> users) {
        String selected = selectedUser().map(UserInfo::username).orElse(null);
        table.setItems(FXCollections.observableArrayList(users));
        if (selected != null) {
            users.stream().filter(u -> u.username().equals(selected)).findFirst().ifPresent(table.getSelectionModel()::select);
        }
    }

    public Optional<UserInfo> selectedUser() {
        return Optional.ofNullable(table.getSelectionModel().getSelectedItem());
    }

    public void setBusy(boolean busy) {
        addButton.setDisable(busy);
        refreshButton.setDisable(busy);
        boolean none = table.getSelectionModel().getSelectedItem() == null;
        editButton.setDisable(busy || none);
        deleteButton.setDisable(busy || none);
    }

    public Optional<NewUser> promptNewUser() {
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        ComboBox<String> role = roleBox("USER");
        Dialog<NewUser> dialog = dialog("Новый пользователь", "Создать",
                form(new String[] {"Логин", "Пароль", "Роль"}, username, password, role));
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
                form(new String[] {"Логин", "Роль", "Новый пароль"}, username, role, password));
        dialog.setResultConverter(button -> button == ButtonType.OK
                ? new UserChange(username.getText().trim(), UserRole.codeOf(role.getValue()), password.getText()) : null);
        return dialog.showAndWait();
    }

    public boolean confirmDelete(String username) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить пользователя «" + username + "»? Действие необратимо.", ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        Dialogs.attach(alert, root);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    public void showInfo(String message) { statusLabel.showInfo(message); }

    public void showError(String message) { statusLabel.showError(message); }

    private static ComboBox<String> roleBox(String selectedCode) {
        ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList(
                UserRole.CODES.stream().map(UserRole::labelOf).toList()));
        box.setValue(UserRole.labelOf(selectedCode));
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static GridPane form(String[] captions, javafx.scene.Node... fields) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        for (int i = 0; i < fields.length; i++) {
            Label caption = new Label(captions[i]);
            caption.setStyle("-fx-text-fill: -color-fg-muted;");
            grid.add(caption, 0, i);
            grid.add(fields[i], 1, i);
            GridPane.setHgrow(fields[i], Priority.ALWAYS);
        }
        grid.setMinWidth(360);
        return grid;
    }

    private <T> Dialog<T> dialog(String title, String okText, Parent content) {
        Dialog<T> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText(okText);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Отмена");
        return Dialogs.attach(dialog, root);
    }
}
