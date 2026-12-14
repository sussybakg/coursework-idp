package org.coursework.client.ui.navigation;

public interface Navigator {
    void showLogin(String message);

    void showMain(String username, java.util.Set<String> permissions);

    default void cancelSessionWork() {}
}
