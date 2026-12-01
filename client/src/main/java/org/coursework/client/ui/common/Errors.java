package org.coursework.client.ui.common;

import org.coursework.client.network.ConnectionException;
import org.coursework.client.network.SessionRestoredException;

public final class Errors {
    private Errors() {}

    public static boolean isConnectionLost(Throwable error) {
        return error instanceof ConnectionException;
    }

    public static String describe(Throwable error) {
        if (error instanceof ConnectionException || error instanceof SessionRestoredException) return error.getMessage();
        return "Непредвиденная ошибка: " + error;
    }
}
