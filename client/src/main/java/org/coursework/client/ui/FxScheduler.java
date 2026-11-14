package org.coursework.client.ui;

import javafx.animation.PauseTransition;
import javafx.util.Duration;

/** {@link Scheduler} на таймере JavaFX: действие выполняется в потоке интерфейса. */
public class FxScheduler implements Scheduler {

    @Override
    public void after(long millis, Runnable action) {
        PauseTransition pause = new PauseTransition(Duration.millis(millis));
        pause.setOnFinished(e -> action.run());
        pause.play();
    }
}
