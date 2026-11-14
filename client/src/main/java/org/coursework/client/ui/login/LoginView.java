package org.coursework.client.ui.login;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

import org.coursework.client.ui.StatusLabel;

/** Только отображение: карточка по центру окна с полями, кнопкой и статусом. Решений не принимает. */
public class LoginView {

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button loginButton = new Button("Войти");
    private final StatusLabel statusLabel = new StatusLabel();
    private final StackPane root = new StackPane();

    public LoginView() {
        Label title = new Label("Вход в систему");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        Label subtitle = new Label("Система обработки документов");
        subtitle.setStyle("-fx-text-fill: -color-fg-muted;");

        usernameField.setPromptText("Логин");
        passwordField.setPromptText("Пароль");
        loginButton.setDefaultButton(true);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(34);

        VBox titles = new VBox(2, title, subtitle);
        titles.setAlignment(Pos.CENTER);

        VBox card = new VBox(12, titles, usernameField, passwordField, loginButton, statusLabel);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(28));
        card.setMaxWidth(360);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle("-fx-background-color: -color-bg-subtle;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: -color-border-default;"
                + "-fx-border-radius: 12;");

        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setTextAlignment(TextAlignment.CENTER);

        root.setPadding(new Insets(24));
        root.getChildren().add(card);
        root.setAlignment(Pos.CENTER);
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

    public void showInfo(String message) { statusLabel.showInfo(message); }

    public void showError(String message) { statusLabel.showError(message); }
}
