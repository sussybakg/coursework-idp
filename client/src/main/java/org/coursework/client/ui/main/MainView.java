package org.coursework.client.ui.main;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import org.coursework.client.ui.common.StatusLabel;

public class MainView {
    private final Button logoutButton = new Button("Выйти");
    private final StatusLabel statusLabel = new StatusLabel(new Insets(6, 16, 8, 16));
    private final BorderPane root = new BorderPane();

    public MainView(String username, Parent documents, Parent users) {
        Label title = new Label("Обработка документов");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        String initial = username == null || username.isBlank() ? "?" : username.substring(0, 1).toUpperCase();
        Label avatar = new Label(initial);
        avatar.setMinSize(28, 28);
        avatar.setMaxSize(28, 28);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color: -color-accent-subtle; -fx-background-radius: 14;"
                + "-fx-text-fill: -color-accent-fg; -fx-font-weight: bold;");
        Label name = new Label(username);

        logoutButton.getStyleClass().addAll("button-outlined", "danger");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, avatar, name, logoutButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 16, 10, 16));
        header.setStyle("-fx-background-color: -color-bg-default;"
                + "-fx-border-color: transparent transparent -color-border-default transparent;");

        TabPane tabs = new TabPane();
        if (documents != null) tabs.getTabs().add(new Tab("Документы", documents));
        if (users != null) tabs.getTabs().add(new Tab("Пользователи", users));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        root.setTop(header);
        if (tabs.getTabs().isEmpty()) {
            Label empty = new Label("Для вашей роли нет доступных разделов");
            empty.setStyle("-fx-text-fill: -color-fg-muted;");
            root.setCenter(empty);
        } else {
            root.setCenter(tabs);
        }
        root.setBottom(statusLabel);
    }

    public Parent root() { return root; }

    public void onLogout(Runnable handler) { logoutButton.setOnAction(e -> handler.run()); }

    public void setBusy(boolean busy) { logoutButton.setDisable(busy); }

    public void showError(String message) {
        statusLabel.showError(message);
    }
}
