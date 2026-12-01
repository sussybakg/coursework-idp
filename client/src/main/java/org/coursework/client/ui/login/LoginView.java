package org.coursework.client.ui.login;

import javafx.application.Platform;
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

import org.coursework.client.ui.common.StatusLabel;

public class LoginView {
    private static final String LOGIN_TEXT = "Войти";
    private static final String BUSY_TEXT = "Вход…";

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button loginButton = new Button(LOGIN_TEXT);
    private final StatusLabel statusLabel = new StatusLabel();
    private final StackPane root = new StackPane();

    public LoginView() {
        Label title = new Label("Добро пожаловать");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        Label subtitle = new Label("Войдите, чтобы работать с документами");
        subtitle.setStyle("-fx-text-fill: -color-fg-muted;");

        usernameField.setPromptText("Введите логин");
        passwordField.setPromptText("Введите пароль");
        usernameField.setPrefHeight(36);
        passwordField.setPrefHeight(36);
        usernameField.setOnAction(e -> passwordField.requestFocus());
        passwordField.setOnAction(e -> loginButton.fire());

        loginButton.setDefaultButton(true);
        loginButton.getStyleClass().add("accent");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(38);

        VBox header = new VBox(6, title, subtitle);
        header.setAlignment(Pos.CENTER);

        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setTextAlignment(TextAlignment.CENTER);

        VBox card = new VBox(6, header, spacer(14), fieldLabel("Логин"), usernameField, spacer(4),
                fieldLabel("Пароль"), passwordField, spacer(12), loginButton, statusLabel);
        card.setPadding(new Insets(32));
        card.setMaxWidth(380);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle("-fx-background-color: -color-bg-default; -fx-background-radius: 14;"
                + "-fx-border-color: -color-border-default; -fx-border-radius: 14;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 28, 0, 0, 8);");

        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: -color-bg-subtle;");
        root.getChildren().add(card);
        root.setAlignment(Pos.CENTER);

        Platform.runLater(usernameField::requestFocus);
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: -color-fg-muted;");
        return label;
    }

    private static Region spacer(double height) {
        Region region = new Region();
        region.setMinHeight(height);
        region.setPrefHeight(height);
        return region;
    }

    public Parent root() { return root; }

    public String username() { return usernameField.getText().trim(); }

    public String password() { return passwordField.getText(); }

    public void onLogin(Runnable handler) { loginButton.setOnAction(e -> handler.run()); }

    public void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        loginButton.setText(busy ? BUSY_TEXT : LOGIN_TEXT);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
        if (!busy && !passwordField.getText().isEmpty()) passwordField.requestFocus();
    }

    public void clearPassword() {
        passwordField.clear();
        passwordField.requestFocus();
    }

    public void showInfo(String message) { statusLabel.showInfo(message); }

    public void showError(String message) { statusLabel.showError(message); }
}
