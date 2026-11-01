package org.coursework.client.ui.users;

import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.Errors;
import org.coursework.client.ui.Navigator;
import org.coursework.client.user.OperationResult;
import org.coursework.client.user.UserApi;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Логика экрана управления пользователями. */
public class UserManagementPresenter {
    private final UserManagementView view;
    private final UserApi userApi;
    private final BackgroundExecutor executor;
    private final Navigator navigator;

    public UserManagementPresenter(UserManagementView view, UserApi userApi,
                                   BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.userApi = userApi;
        this.executor = executor;
        this.navigator = navigator;
        view.onRegister(this::register);
        view.onDelete(this::delete);
        view.onLogout(this::logout);
    }

    private void register() {
        String username = view.newUsername();
        String password = view.newPassword();
        if (username.isEmpty() || password.isEmpty()) {
            view.showError("Введите логин и пароль нового пользователя");
            return;
        }
        call(() -> userApi.register(username, password), result -> {
            if (result.success()) view.clearRegisterForm();
            showResult(result);
        });
    }

    private void delete() {
        String username = view.usernameToDelete();
        if (username.isEmpty()) {
            view.showError("Введите логин удаляемого пользователя");
            return;
        }
        if (!view.confirmDelete(username)) return;
        call(() -> userApi.deleteUser(username), result -> {
            if (result.success()) view.clearDeleteForm();
            showResult(result);
        });
    }

    private void logout() {
        call(userApi::logout, result -> {
            if (result.success()) navigator.showLogin("Вы вышли из аккаунта");
            else view.showError(result.message());
        });
    }

    /** Общий каркас: заблокировать кнопки, выполнить в фоне, разобрать результат, обработать обрыв связи. */
    private void call(Supplier<OperationResult> work, Consumer<OperationResult> onResult) {
        view.setBusy(true);
        executor.run(work, result -> {
            view.setBusy(false);
            onResult.accept(result);
        }, error -> {
            if (Errors.isConnectionLost(error)) {
                navigator.showLogin("Соединение потеряно, войдите снова");
            } else {
                view.setBusy(false);
                view.showError(Errors.describe(error));
            }
        });
    }

    private void showResult(OperationResult result) {
        if (result.success()) view.showInfo(result.message());
        else view.showError(result.message());
    }
}
