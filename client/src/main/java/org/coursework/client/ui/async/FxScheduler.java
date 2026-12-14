package org.coursework.client.ui.async;

import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.util.HashSet;
import java.util.Set;

public class FxScheduler implements Scheduler {
    private final Set<PauseTransition> pending = new HashSet<>();

    @Override
    public void after(long millis, Runnable action) {
        PauseTransition pause = new PauseTransition(Duration.millis(millis));
        pending.add(pause);
        pause.setOnFinished(e -> {
            pending.remove(pause);
            action.run();
        });
        pause.play();
    }

    @Override
    public void cancelAll() {
        pending.forEach(PauseTransition::stop);
        pending.clear();
    }
}
