package org.coursework.client.ui.login;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Только отображение: поля, кнопка, статус. Решений не принимает. */
public class LoginView {
    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button loginButton = new Button("Войти");
    private final Label statusLabel = new Label();
    private final VBox root = new VBox(10);

    public LoginView() {
        usernameField.setPromptText("Логин");
        passwordField.setPromptText("Пароль");
        statusLabel.setWrapText(true);
        loginButton.setDefaultButton(true);

        root.setPadding(new Insets(24));
        root.setAlignment(Pos.CENTER_LEFT);
        root.getChildren().addAll(new Label("Вход в систему"), usernameField, passwordField, loginButton, statusLabel);
    }

    public Parent root() { return root; }

    public String username() { return usernameField.getText().trim(); }

    public String password() { return passwordField.getText(); }

    public void onLogin(Runnable handler) { loginButton.setOnAction(e -> handler.run()); }

    public void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
    }

    public void clearPassword() { passwordField.clear(); }

    public void showInfo(String message) { show(message, "-fx-text-fill: #2e7d32;"); }

    public void showError(String message) { show(message, "-fx-text-fill: #c62828;"); }

    private void show(String message, String style) {
        statusLabel.setStyle(style);
        statusLabel.setText(message);
    }
}
