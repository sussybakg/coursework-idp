package org.coursework.client.ui;

import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.ui.documents.DocumentsPresenter;
import org.coursework.client.ui.documents.DocumentsView;
import org.coursework.client.ui.login.LoginPresenter;
import org.coursework.client.ui.login.LoginView;
import org.coursework.client.ui.main.MainPresenter;
import org.coursework.client.ui.main.MainView;
import org.coursework.client.ui.users.UserManagementPresenter;
import org.coursework.client.ui.users.UserManagementView;
import org.coursework.client.user.UserApi;

/** Создаёт экраны (view + presenter) и показывает их в окне. */
public class StageNavigator implements Navigator {
    private final UserApi userApi;
    private final DocumentApi documentApi;
    private final BackgroundExecutor executor;
    private final Scheduler scheduler = new FxScheduler();
    private final Scene scene = new Scene(new StackPane(), 1100, 720);

    public StageNavigator(Stage stage, UserApi userApi, DocumentApi documentApi, BackgroundExecutor executor) {
        this.userApi = userApi;
        this.documentApi = documentApi;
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
    public void showMain(String username) {
        DocumentsView documentsView = new DocumentsView();
        new DocumentsPresenter(documentsView, documentApi, executor, scheduler, this);

        UserManagementView usersView = new UserManagementView();
        new UserManagementPresenter(usersView, userApi, executor, this);

        MainView mainView = new MainView(username, documentsView.root(), usersView.root());
        new MainPresenter(mainView, userApi, executor, this);
        scene.setRoot(mainView.root());
    }
}
