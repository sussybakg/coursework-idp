package org.coursework.client.ui.login;

import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.Errors;
import org.coursework.client.ui.Navigator;
import org.coursework.client.user.OperationResult;
import org.coursework.client.user.UserApi;

/** Логика экрана входа: проверить ввод, вызвать API в фоне, показать результат или перейти дальше. */
public class LoginPresenter {
    private final LoginView view;
    private final UserApi userApi;
    private final BackgroundExecutor executor;
    private final Navigator navigator;

    public LoginPresenter(LoginView view, UserApi userApi, BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.userApi = userApi;
        this.executor = executor;
        this.navigator = navigator;
        view.onLogin(this::login);
    }

    private void login() {
        String username = view.username();
        String password = view.password();
        if (username.isEmpty() || password.isEmpty()) {
            view.showError("Введите логин и пароль");
            return;
        }
        view.setBusy(true);
        executor.run(() -> userApi.login(username, password),
                result -> onResult(username, result),
                this::onError);
    }

    private void onResult(String username, OperationResult result) {
        view.setBusy(false);
        if (result.success()) {
            navigator.showUsers(username);
        } else {
            view.showError(result.message());
            view.clearPassword();
        }
    }

    private void onError(Throwable error) {
        view.setBusy(false);
        view.showError(Errors.describe(error));
    }
}
