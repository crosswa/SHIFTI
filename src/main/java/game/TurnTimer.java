package game;

import java.util.function.IntConsumer;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

public class TurnTimer {

    private Timeline countdown;
    private long deadline;

    public void start(int seconds, IntConsumer display, Runnable onExpired) {
        if (seconds <= 0) {
            throw new IllegalArgumentException("Turn duration must be positive");
        }

        stop();
        deadline = System.nanoTime() + seconds * 1_000_000_000L;
        display.accept(seconds);

        Timeline timer = new Timeline();
        timer.getKeyFrames().add(new KeyFrame(Duration.millis(100), event -> {
            if (countdown != timer) {
                return;
            }
            int remaining = getSecondsRemaining();
            display.accept(remaining);
            if (remaining == 0 && countdown == timer) {
                stop();
                onExpired.run();
            }
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        countdown = timer;
        timer.play();
    }

    public int getSecondsRemaining() {
        long remaining = deadline - System.nanoTime();
        if (deadline == 0 || remaining <= 0) {
            return 0;
        }
        return (int) ((remaining + 999_999_999L) / 1_000_000_000L);
    }

    public void stop() {
        if (countdown != null) {
            countdown.stop();
            countdown = null;
        }
        deadline = 0;
    }
}
