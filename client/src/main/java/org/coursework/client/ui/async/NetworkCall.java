package org.coursework.client.ui.async;

import java.util.function.Consumer;
import java.util.function.Supplier;
import org.coursework.client.ui.common.Errors;
import org.coursework.client.ui.navigation.Navigator;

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
