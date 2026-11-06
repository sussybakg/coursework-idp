package org.coursework.client.ui.main;

import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.Navigator;
import org.coursework.client.ui.NetworkCall;
import org.coursework.client.user.UserApi;

/** Выход из аккаунта: общий для всех вкладок. */
public class MainPresenter {
    private final MainView view;
    private final UserApi userApi;
    private final Navigator navigator;
    private final NetworkCall call;

    public MainPresenter(MainView view, UserApi userApi, BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.userApi = userApi;
        this.navigator = navigator;
        this.call = new NetworkCall(executor, navigator, view::setBusy, view::showError);
        view.onLogout(this::logout);
    }

    private void logout() {
        call.run(userApi::logout, result -> {
            if (result.success()) navigator.showLogin("Вы вышли из аккаунта");
            else view.showError(result.message());
        });
    }
}
