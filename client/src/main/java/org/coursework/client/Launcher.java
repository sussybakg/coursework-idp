package org.coursework.client;

import javafx.application.Application;

/** Отдельная точка входа: запуск из IDE напрямую через Application без неё падает из-за модулей JavaFX. */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
