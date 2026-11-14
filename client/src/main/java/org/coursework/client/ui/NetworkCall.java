package org.coursework.client.ui;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Общий каркас вызова сервера из экрана: заблокировать кнопки, выполнить в фоне, снять блокировку,
 * а при потере связи вернуться на экран входа. Выносит повторяющийся код из презентеров.
 */
public class NetworkCall {
    private final BackgroundExecutor executor;
    private final Navigator navigator;
    private final Consumer<Boolean> busy;
    private final Consumer<String> errorSink;

    public NetworkCall(BackgroundExecutor executor, Navigator navigator,
                       Consumer<Boolean> busy, Consumer<String> errorSink) {
        this.executor = executor;
        this.navigator = navigator;
        this.busy = busy;
        this.errorSink = errorSink;
    }

    /** onSuccess вызывается в потоке JavaFX. */
    public <T> void run(Supplier<T> work, Consumer<T> onSuccess) {
        busy.accept(true);
        executor.run(work, result -> {
            busy.accept(false);
            onSuccess.accept(result);
        }, error -> {
            if (Errors.isConnectionLost(error)) {
                navigator.showLogin("Соединение потеряно, войдите снова");
            } else {
                busy.accept(false);
                errorSink.accept(Errors.describe(error));
            }
        });
    }

    /**
     * Вызов без блокировки кнопок: для фонового опроса, пока пользователь работает дальше.
     * При потере связи возвращает на экран входа; при другой ошибке вызывает onFailure и показывает её текст.
     */
    public <T> void runQuiet(Supplier<T> work, Consumer<T> onSuccess, Runnable onFailure) {
        executor.run(work, onSuccess, error -> {
            if (Errors.isConnectionLost(error)) {
                navigator.showLogin("Соединение потеряно, войдите снова");
            } else {
                onFailure.run();
                errorSink.accept(Errors.describe(error));
            }
        });
    }
}
