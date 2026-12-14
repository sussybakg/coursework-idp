package org.coursework.client.ui.async;

public interface Scheduler {
    void after(long millis, Runnable action);

    default void cancelAll() {}
}
