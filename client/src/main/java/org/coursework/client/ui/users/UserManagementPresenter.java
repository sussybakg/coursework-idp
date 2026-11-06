package org.coursework.client.ui.users;

import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.Navigator;
import org.coursework.client.ui.NetworkCall;
import org.coursework.client.user.OperationResult;
import org.coursework.client.user.UserApi;

/** Логика вкладки «Пользователи». */
public class UserManagementPresenter {
    private final UserManagementView view;
    private final UserApi userApi;
    private final NetworkCall call;

    public UserManagementPresenter(UserManagementView view, UserApi userApi,
                                   BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.userApi = userApi;
        this.call = new NetworkCall(executor, navigator, view::setBusy, view::showError);
        view.onRegister(this::register);
        view.onDelete(this::delete);
    }

    private void register() {
        String username = view.newUsername();
        String password = view.newPassword();
        if (username.isEmpty() || password.isEmpty()) {
            view.showError("Введите логин и пароль нового пользователя");
            return;
        }
        call.run(() -> userApi.register(username, password), result -> {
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
        call.run(() -> userApi.deleteUser(username), result -> {
            if (result.success()) view.clearDeleteForm();
            showResult(result);
        });
    }

    private void showResult(OperationResult result) {
        if (result.success()) view.showInfo(result.message());
        else view.showError(result.message());
    }
}
