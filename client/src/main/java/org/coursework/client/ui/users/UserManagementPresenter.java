package org.coursework.client.ui.users;

import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.client.user.OperationResult;
import org.coursework.client.user.UserApi;
import org.coursework.client.user.UserInfo;

public class UserManagementPresenter {
    private final UserManagementView view;
    private final UserApi userApi;
    private final NetworkCall call;

    public UserManagementPresenter(UserManagementView view, UserApi userApi,
                                   BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.userApi = userApi;
        this.call = new NetworkCall(executor, navigator, view::setBusy, view::showError);
        view.onAdd(this::add);
        view.onEdit(this::edit);
        view.onReset(this::reset);
        view.onDelete(this::delete);
        view.onRefresh(this::refresh);
        refresh();
    }

    private void refresh() {
        call.run(userApi::list, result -> {
            if (result.success()) view.setUsers(result.users());
            else view.showError(result.message());
        });
    }

    private void add() {
        view.promptNewUser().ifPresent(user -> {
            if (user.username().isEmpty() || user.password().isEmpty()) {
                view.showError("Введите логин и пароль нового пользователя");
                return;
            }
            call.run(() -> userApi.register(user.username(), user.password(), user.role()), result -> afterChange(result));
        });
    }

    private void edit() {
        UserInfo selected = view.selectedUser().orElse(null);
        if (selected == null) return;
        view.promptEdit(selected).ifPresent(change -> {
            boolean roleChanged = !change.role().equals(selected.role());
            boolean renamed = !change.username().equals(selected.username());
            if (change.username().isEmpty()) {
                view.showError("Логин не может быть пустым");
                return;
            }
            if (!renamed && !roleChanged && change.password().isEmpty()) {
                view.showInfo("Изменений нет");
                return;
            }
            call.run(() -> userApi.update(selected.username(), renamed ? change.username() : null, roleChanged ? change.role() : null, change.password()),
                    result -> afterChange(result));
        });
    }

    private void reset() {
        view.selectedUser().ifPresent(user -> view.promptReset(user.username()).ifPresent(password ->
                call.run(() -> userApi.update(user.username(), null, null, password), this::afterChange)));
    }

    private void delete() {
        UserInfo selected = view.selectedUser().orElse(null);
        if (selected == null || !view.confirmDelete(selected.username())) return;
        call.run(() -> userApi.deleteUser(selected.username()), result -> afterChange(result));
    }

    private void afterChange(OperationResult result) {
        if (result.success()) {
            view.showInfo(result.message());
            refresh();
        } else {
            view.showError(result.message());
        }
    }
}
