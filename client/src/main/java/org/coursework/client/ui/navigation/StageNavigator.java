package org.coursework.client.ui.navigation;

import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.FxScheduler;
import org.coursework.client.ui.async.Scheduler;
import org.coursework.client.ui.documents.DocumentsPresenter;
import org.coursework.client.ui.documents.DocumentsView;
import org.coursework.client.ui.login.LoginPresenter;
import org.coursework.client.ui.login.LoginView;
import org.coursework.client.ui.main.MainPresenter;
import org.coursework.client.ui.main.MainView;
import org.coursework.client.ui.users.UserManagementPresenter;
import org.coursework.client.ui.users.UserManagementView;
import org.coursework.client.user.UserApi;

public class StageNavigator implements Navigator {
    private final UserApi userApi;
    private final DocumentApi documentApi;
    private final BackgroundExecutor executor;
    private final Scheduler scheduler = new FxScheduler();
    private final Scene scene = new Scene(new StackPane(), 1180, 760);

    public StageNavigator(Stage stage, UserApi userApi, DocumentApi documentApi, BackgroundExecutor executor) {
        this.userApi = userApi;
        this.documentApi = documentApi;
        this.executor = executor;
        stage.setMinWidth(980);
        stage.setMinHeight(620);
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
    public void showMain(String username, java.util.Set<String> permissions) {
        javafx.scene.Parent documents = null;
        if (permissions.contains("DOCUMENT_READ")) {
            DocumentsView documentsView = new DocumentsView(permissions);
            new DocumentsPresenter(documentsView, documentApi, executor, scheduler, this);
            documents = documentsView.root();
        }

        javafx.scene.Parent users = null;
        if (permissions.contains("USER_MANAGE")) {
            UserManagementView usersView = new UserManagementView();
            new UserManagementPresenter(usersView, userApi, executor, this);
            users = usersView.root();
        }

        MainView mainView = new MainView(username, documents, users);
        new MainPresenter(mainView, userApi, executor, this);
        scene.setRoot(mainView.root());
    }
}
