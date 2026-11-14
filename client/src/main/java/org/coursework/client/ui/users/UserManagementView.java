package org.coursework.client.ui.users;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.coursework.client.ui.StatusLabel;

/** Вкладка «Пользователи»: две карточки по центру (регистрация и удаление). Только отображение. */
public class UserManagementView {

    private final TextField newUsernameField = new TextField();
    private final PasswordField newPasswordField = new PasswordField();
    private final Button registerButton = new Button("Зарегистрировать");
    private final TextField deleteUsernameField = new TextField();
    private final Button deleteButton = new Button("Удалить");
    private final StatusLabel statusLabel = new StatusLabel();
    private final StackPane root = new StackPane();

    public UserManagementView() {
        newUsernameField.setPromptText("Логин нового пользователя");
        newPasswordField.setPromptText("Пароль");
        deleteUsernameField.setPromptText("Логин удаляемого пользователя");
        registerButton.setDefaultButton(false);
        registerButton.setMaxWidth(Double.MAX_VALUE);
        deleteButton.setMaxWidth(Double.MAX_VALUE);

        VBox registerCard = card("Регистрация пользователя", newUsernameField, newPasswordField, registerButton);
        VBox deleteCard = card("Удаление пользователя", deleteUsernameField, deleteButton);

        statusLabel.setMaxWidth(Double.MAX_VALUE);

        VBox column = new VBox(16, registerCard, deleteCard, statusLabel);
        column.setMaxWidth(420);
        column.setMaxHeight(Region.USE_PREF_SIZE);

        root.setPadding(new Insets(32, 24, 24, 24));
        root.setAlignment(Pos.TOP_CENTER);
        root.getChildren().add(column);
    }

    private static VBox card(String title, Node... content) {
        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        VBox box = new VBox(10, heading);
        box.getChildren().addAll(content);
        box.setPadding(new Insets(18));
        box.setStyle("-fx-background-color: -color-bg-subtle;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: -color-border-default;"
                + "-fx-border-radius: 10;");
        return box;
    }

    public Parent root() { return root; }

    public String newUsername() { return newUsernameField.getText().trim(); }

    public String newPassword() { return newPasswordField.getText(); }

    public String usernameToDelete() { return deleteUsernameField.getText().trim(); }

    public void onRegister(Runnable handler) { registerButton.setOnAction(e -> handler.run()); }

    public void onDelete(Runnable handler) { deleteButton.setOnAction(e -> handler.run()); }

    public void setBusy(boolean busy) {
        registerButton.setDisable(busy);
        deleteButton.setDisable(busy);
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

    public void showInfo(String message) { statusLabel.showInfo(message); }

    public void showError(String message) { statusLabel.showError(message); }
}
