package org.coursework.client.ui.async;

import javafx.animation.PauseTransition;
import javafx.util.Duration;

public class FxScheduler implements Scheduler {
    @Override
    public void after(long millis, Runnable action) {
        PauseTransition pause = new PauseTransition(Duration.millis(millis));
        pause.setOnFinished(e -> action.run());
        pause.play();
    }
}
