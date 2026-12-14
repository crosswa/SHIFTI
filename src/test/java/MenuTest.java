import app.Main;
import controllers.BoardController;
import game.GameSettings;
import game.GameSettings.Connection;
import game.Modes;
import game.TurnTimer;
import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

// Run on a computer with a graphical desktop. No server is needed.
public class MenuTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Object field(Object owner, String name) throws Exception {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    private static Button button(Parent root, String text) {
        root.applyCss();
        return root.lookupAll(".button").stream()
                .filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().trim().equals(text))
                .findFirst().orElseThrow();
    }

    private static void win(BoardController board, Scene scene) {
        String[] state = board.createNetworkState(1, 1, true).split("\\|");
        state[1] = "1";
        state[2] = "1";
        state[3] = "0";
        state[7] = "false";
        state[8] = "0";
        state[9] = "false";
        state[26] = "2";
        state[27] = "10";
        board.receiveState(state);
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.RIGHT,
                false, false, false, false));
    }

    public static void main(String[] args) throws Exception {
        //Keep test wins out of the real leaderboard file.
        java.nio.file.Path scores = java.nio.file.Files.createTempFile("leaderboard", ".properties");
        scores.toFile().deleteOnExit();
        System.setProperty("shifti.leaderboard", scores.toString());
        CompletableFuture.delayedExecutor(15, TimeUnit.SECONDS).execute(() -> {
            System.err.println("FAIL MenuTest timed out. A working JavaFX display is required.");
            System.exit(1);
        });
        try {
            FutureTask<Void> test = new FutureTask<>(() -> {
                Stage stage = new Stage();
                try {
                    Main main = new Main();
                    main.start(stage);
                    button(stage.getScene().getRoot(), "Start Classic").fire();
                    button(stage.getScene().getRoot(), "Back").fire();
                    button(stage.getScene().getRoot(), "Rules").fire();
                    button(stage.getScene().getRoot(), "Back").fire();
                    button(stage.getScene().getRoot(), "Game Modes").fire();
                    button(stage.getScene().getRoot(), "Custom").fire();
                    check(stage.getScene().lookup("#timerCheck") != null, "Custom menu opened");
                    button(stage.getScene().getRoot(), "Back").fire();
                    System.out.println("PASS GUI-01 Main, Classic, Rules, Modes and Custom navigation");

                    main.showGame(new GameSettings(Modes.Custom, 3, 2, Connection.LOCAL, 60, false));
                    BoardController board = (BoardController) field(main, "activeController");
                    Scene scene = stage.getScene();
                    check(!scene.lookup("#gameOverScreen").isVisible(), "Popup starts hidden");
                    win(board, scene);
                    check(board.isGameOver() && scene.lookup("#gameOverScreen").isVisible(),
                            "Goal step opens the popup");
                    check(scene.lookup("#gameContent").isDisabled(), "Game input disabled after winning");
                    check(((TurnTimer) field(main, "turnTimer")).getSecondsRemaining() == 0,
                            "Winning stops the timer");
                    System.out.println("PASS GUI-02 Winning step, popup and timer cleanup");

                    ((Button) scene.lookup("#tryAgainButton")).fire();
                    check(!board.isGameOver() && board.getCurrentPlayer() == 1, "Retry resets the game");
                    check(!scene.lookup("#gameOverScreen").isVisible(), "Retry hides the popup");
                    //26 fixed fields + 3 players x 2 pieces x (row, col) + 3 capture counts
                    check(board.createNetworkState(0, 0, false).split("\\|").length == 41,
                            "Retry retains three players and two pieces");
                    check(board.getScoreboard().getWins(1) == 1,
                            "Scoreboard keeps wins across Try Again");
                    check(((javafx.scene.control.Label) scene.lookup("#scoreboardLabel")).getText()
                            .startsWith("Player 1  W: 1"), "Scoreboard strip shows the win");
                    win(board, scene);
                    ((Button) scene.lookup("#mainMenuButton")).fire();
                    check(stage.getScene().lookup("#classicSelect") != null, "Popup returns to main menu");
                    System.out.println("PASS GUI-03 Retry settings and popup navigation");
                    return null;
                } finally {
                    stage.close();
                }
            });
            Platform.startup(test);
            test.get(10, TimeUnit.SECONDS);
            Platform.exit();
            System.out.println("3/3 menu and game-over test groups passed.");
            System.exit(0);
        } catch (Throwable error) {
            error.printStackTrace();
            Platform.exit();
            System.exit(1);
        }
    }
}
