package org.coursework.client.ui.users;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Экран после входа: регистрация и удаление пользователей, выход. Только отображение. */
public class UserManagementView {
    private final TextField newUsernameField = new TextField();
    private final PasswordField newPasswordField = new PasswordField();
    private final Button registerButton = new Button("Зарегистрировать");
    private final TextField deleteUsernameField = new TextField();
    private final Button deleteButton = new Button("Удалить");
    private final Button logoutButton = new Button("Выйти из аккаунта");
    private final Label statusLabel = new Label();
    private final VBox root = new VBox(10);

    public UserManagementView(String currentUsername) {
        newUsernameField.setPromptText("Логин нового пользователя");
        newPasswordField.setPromptText("Пароль");
        deleteUsernameField.setPromptText("Логин удаляемого пользователя");
        statusLabel.setWrapText(true);

        root.setPadding(new Insets(24));
        root.getChildren().addAll(
                new Label("Вы вошли как: " + currentUsername),
                new Separator(),
                new Label("Регистрация пользователя"), newUsernameField, newPasswordField, registerButton,
                new Separator(),
                new Label("Удаление пользователя"), deleteUsernameField, deleteButton,
                new Separator(),
                logoutButton, statusLabel);
    }

    public Parent root() { return root; }

    public String newUsername() { return newUsernameField.getText().trim(); }

    public String newPassword() { return newPasswordField.getText(); }

    public String usernameToDelete() { return deleteUsernameField.getText().trim(); }

    public void onRegister(Runnable handler) { registerButton.setOnAction(e -> handler.run()); }

    public void onDelete(Runnable handler) { deleteButton.setOnAction(e -> handler.run()); }

    public void onLogout(Runnable handler) { logoutButton.setOnAction(e -> handler.run()); }

    public void setBusy(boolean busy) {
        registerButton.setDisable(busy);
        deleteButton.setDisable(busy);
        logoutButton.setDisable(busy);
    }

    public void clearRegisterForm() {
        newUsernameField.clear();
        newPasswordField.clear();
    }

    public void clearDeleteForm() { deleteUsernameField.clear(); }

    public boolean confirmDelete(String username) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить пользователя «" + username + "»? Действие необратимо.", ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    public void showInfo(String message) { show(message, "-fx-text-fill: #2e7d32;"); }

    public void showError(String message) { show(message, "-fx-text-fill: #c62828;"); }

    private void show(String message, String style) {
        statusLabel.setStyle(style);
        statusLabel.setText(message);
    }
}
