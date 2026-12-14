package org.coursework.client.ui.main;

import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.client.user.UserApi;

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
        navigator.cancelSessionWork();
        call.run(userApi::logout, result -> {
            if (result.success()) navigator.showLogin("Вы вышли из аккаунта");
            else view.showError(result.message());
        });
    }
}
