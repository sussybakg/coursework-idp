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

import org.coursework.client.ui.StatusLabel;

/** Каркас после входа: имя пользователя, кнопка выхода и вкладки с содержимым. */
public class MainView {
    private final Button logoutButton = new Button("Выйти из аккаунта");
    private final StatusLabel statusLabel = new StatusLabel();
    private final BorderPane root = new BorderPane();

    public MainView(String username, Parent documents, Parent users) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, new Label("Вы вошли как: " + username), spacer, logoutButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 16, 10, 16));

        TabPane tabs = new TabPane(new Tab("Документы", documents), new Tab("Пользователи", users));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        statusLabel.setPadding(new Insets(0, 16, 8, 16));
        root.setTop(header);
        root.setCenter(tabs);
        root.setBottom(statusLabel);
    }

    public Parent root() { return root; }

    public void onLogout(Runnable handler) { logoutButton.setOnAction(e -> handler.run()); }

    public void setBusy(boolean busy) { logoutButton.setDisable(busy); }

    public void showError(String message) {
        statusLabel.showError(message);
    }
}
