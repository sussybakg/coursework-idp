package org.coursework.client.ui;

import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.coursework.client.ui.login.LoginPresenter;
import org.coursework.client.ui.login.LoginView;
import org.coursework.client.ui.users.UserManagementPresenter;
import org.coursework.client.ui.users.UserManagementView;
import org.coursework.client.user.UserApi;

/** Создаёт экраны (view + presenter) и показывает их в окне. */
public class StageNavigator implements Navigator {
    private final Stage stage;
    private final UserApi userApi;
    private final BackgroundExecutor executor;
    private final Scene scene = new Scene(new StackPane(), 420, 380);

    public StageNavigator(Stage stage, UserApi userApi, BackgroundExecutor executor) {
        this.stage = stage;
        this.userApi = userApi;
        this.executor = executor;
        stage.setScene(scene);
    }

    @Override
    public void showLogin(String message) {
        LoginView view = new LoginView();
        new LoginPresenter(view, userApi, executor, this);
        if (message != null) view.showInfo(message);
        scene.setRoot(view.root());
    }

    @Override
    public void showUsers(String username) {
        UserManagementView view = new UserManagementView(username);
        new UserManagementPresenter(view, userApi, executor, this);
        scene.setRoot(view.root());
    }
}
