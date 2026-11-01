package org.coursework.client.ui;

import org.coursework.client.network.ConnectionException;

public final class Errors {
    private Errors() {}

    public static boolean isConnectionLost(Throwable error) {
        return error instanceof ConnectionException;
    }

    public static String describe(Throwable error) {
        if (error instanceof ConnectionException) return error.getMessage();
        return "Непредвиденная ошибка: " + error;
    }
}
