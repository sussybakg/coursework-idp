package org.coursework.client.ui.async;

import javafx.concurrent.Task;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Tasks and callbacks belong to the current UI session (managed on the FX thread). */
public class BackgroundExecutor {
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "network");
        thread.setDaemon(true);
        return thread;
    });
    private final Set<Task<?>> tasks = new HashSet<>();
    private long generation;

    public <T> void run(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        long owner = generation;
        Task<T> task = new Task<>() {
            @Override protected T call() { return work.get(); }
        };
        tasks.add(task);
        task.setOnSucceeded(e -> {
            tasks.remove(task);
            if (owner == generation) onSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            tasks.remove(task);
            if (owner == generation) onError.accept(task.getException());
        });
        task.setOnCancelled(e -> tasks.remove(task));
        executor.execute(task);
    }

    public void cancelPending() {
        generation++;
        for (Task<?> task : Set.copyOf(tasks)) task.cancel(true);
        tasks.clear();
    }

    public void shutdown() {
        cancelPending();
        executor.shutdownNow();
    }
}
