package org.coursework.client.ui;

/** Отложенный вызов в потоке интерфейса. Нужен для опроса статуса; интерфейс позволяет подменить время в проверках. */
public interface Scheduler {
    void after(long millis, Runnable action);
}
