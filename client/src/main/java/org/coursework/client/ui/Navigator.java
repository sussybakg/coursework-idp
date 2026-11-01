package org.coursework.client.ui;

/** Переходы между экранами. Презентеры знают только этот интерфейс, а не то, как устроено окно. */
public interface Navigator {
    /** @param message необязательное сообщение над формой, например «Вы вышли из аккаунта» */
    void showLogin(String message);

    void showUsers(String username);
}
