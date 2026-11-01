package org.coursework.client.ui;

import javafx.concurrent.Task;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Выполняет сетевые вызовы вне потока JavaFX, чтобы окно не «зависало», а результат отдаёт обратно в него.
 * Поток один, поэтому запросы к серверу идут строго по очереди.
 */
public class BackgroundExecutor {
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "network");
        thread.setDaemon(true);
        return thread;
    });

    /** onSuccess и onError вызываются в потоке JavaFX. */
    public <T> void run(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return work.get();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        executor.execute(task);
    }

    public void shutdown() {
        executor.shutdown();
    }
}
