package app;

import controllers.BoardController;
import controllers.ClassicController;
import controllers.CustomController;
import controllers.LeaderboardController;
import controllers.MainMenuController;
import controllers.ModeController;
import controllers.OneVOneController;
import controllers.RulesController;
import controllers.TimedController;
import game.BotPlayer;
import game.GameSettings;
import game.Modes;
import game.TurnTimer;
import game.diceCycle2;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import network.Client;

public class Main extends Application {

    private Stage window;
    private final BotPlayer bot = new BotPlayer();
    private final TurnTimer turnTimer = new TurnTimer();
    private int timedTurnSeconds;
    private int timerPlayer;
    private Client activeClient;
    private BoardController activeController;
    private GameSettings activeSettings;
    private final diceCycle2 dice = new diceCycle2();

    @Override
    public void start(Stage stage) throws Exception {
        window = stage;
        window.setOnHidden(event -> {
            bot.stop();
            turnTimer.stop();
            activeController = null;
            closeClient();
        });
        window.setTitle("Minotaur's Maze");
        window.setResizable(false);
        showMainMenu();
        window.show();
    }

    public void showPage(String file) throws Exception {
        showMenu(file);
    }

    public void showMainMenu() throws Exception {
        showMenu("/MainMenu.fxml");
    }

    private void showMenu(String resource) throws Exception {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource(resource));
        Parent root = loader.load();
        Object controller = loader.getController();

        if (controller instanceof MainMenuController menu) {
            menu.setMain(this);
        } else if (controller instanceof ClassicController menu) {
            menu.setMain(this);
        } else if (controller instanceof RulesController menu) {
            menu.setMain(this);
        } else if (controller instanceof ModeController menu) {
            menu.setMain(this);
        } else if (controller instanceof OneVOneController menu) {
            menu.setMain(this);
        } else if (controller instanceof TimedController menu) {
            menu.setMain(this);
        } else if (controller instanceof CustomController menu) {
            menu.setMain(this);
        } else if (controller instanceof LeaderboardController menu) {
            menu.setMain(this);
        }
        
        bot.stop();
        turnTimer.stop();
        activeController = null;
        closeClient();
        window.setScene(new Scene(root));
        window.sizeToScene();
    }

    public void showGame(Modes mode) throws Exception {
        showGame(mode, 2);
    }

    public void showGame(Modes mode, int playerCount) throws Exception {
        showGame(mode, playerCount, false);
    }

    public void showGame(Modes mode, int playerCount, boolean online) throws Exception {
        showGame(mode, playerCount, online, mode == Modes.Timed ? 60 : 0);
    }

    public void showTimedGame(int seconds) throws Exception {
        if (seconds <= 0) {
            throw new IllegalArgumentException("Turn duration must be positive");
        }
        showGame(Modes.Timed, 2, false, seconds);
    }

    private void showGame(Modes mode, int playerCount, boolean online, int turnSeconds) throws Exception {
        showGame(GameSettings.forMode(mode, playerCount, online, turnSeconds));
    }

    public void showGame(GameSettings settings) throws Exception {
        boolean online = settings.online();

        Stage stage = window;
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/Board.fxml"));

        loader.setControllerFactory(controllerClass -> {
            if (controllerClass == BoardController.class) {
                return new BoardController(settings);
            }

            throw new IllegalArgumentException(
                    "Unexpected controller: " + controllerClass.getName());
        });

        Parent root = loader.load();
        BoardController controller = loader.getController();
        closeClient();
        activeController = controller;
        activeSettings = settings;
        controller.setMain(this);
        bot.activate(controller);
        turnTimer.stop();
        timerPlayer = 0;
        timedTurnSeconds = settings.turnSeconds();

        final int[] myPlayer = {online ? 0 : 1};
        final Client[] clientHolder = {null};
        activeClient = null;

        if (online) {
            Client client = new Client("127.0.0.1", 5000, message -> {
                Platform.runLater(() -> {
                    if (activeController != controller) {
                        return;
                    }
                    String[] data = message.split("\\|");

                    if (data[0].equals("PLAYER") && data.length == 2) {
                        try {
                            myPlayer[0] = Integer.parseInt(data[1]);
                            controller.setLocalPlayer(myPlayer[0]);

                            System.out.println("You are player " + myPlayer[0]);

                            if (myPlayer[0] == 1) {
                                sendState(clientHolder[0], controller);
                            }

                            controller.setRollAvailable(
                                    myPlayer[0] == controller.getCurrentPlayer()
                                            && !dice.hasRolled());
                            updateTurnTimer(stage, controller, clientHolder[0],
                                    myPlayer[0], online, false);

                        } catch (NumberFormatException error) {
                            System.err.println(
                                    "Invalid player assignment: " + message);
                        }

                    } else if (data[0].equals("STATE")) {
                        controller.receiveState(data);

                        boolean rolled = Boolean.parseBoolean(data[6]);

                        if (rolled) {
                            int dieA = Integer.parseInt(data[4]);
                            int dieB = Integer.parseInt(data[5]);

                            dice.setValues(dieA, dieB);
                            controller.showRoll(face(dieA), face(dieB));

                        } else {
                            dice.reset();
                        }

                        controller.setRollAvailable(
                                !rolled
                                        && myPlayer[0] == controller.getCurrentPlayer());

                        updateTurnTimer(stage, controller, clientHolder[0],
                                myPlayer[0], online, false);
                        updateTitle(stage, controller);
                    }
                });
            });

            clientHolder[0] = client;
            activeClient = client;
            controller.setClient(client);
        }

        Scene scene = new Scene(root);

        scene.setOnKeyPressed(event -> {
            if (controller.isBotTurn()) {
                return;
            }
            if (online && (myPlayer[0] == 0
                    || myPlayer[0] != controller.getCurrentPlayer())) {
                return;
            }

            controller.handleKey(event.getCode());
        });

        controller.setOnRollDice(() -> {
            if (controller.isBotTurn()) {
                return;
            }
            if (online && myPlayer[0] != controller.getCurrentPlayer()) {
                return;
            }

            rollForTurn(
                    stage,
                    controller,
                    clientHolder[0],
                    myPlayer[0],
                    online);

            root.requestFocus();
        });

        controller.setOnAction(() -> {
            if (!controller.isGameOver() && controller.isTurnComplete()) {
                controller.advanceTurn();
                prepareTurn(stage, controller, myPlayer[0], online);
            } else {
                updateTitle(stage, controller);
            }

            if (online) {
                sendState(clientHolder[0], controller);
            }
            bot.schedule(controller, dice::hasRolled,
                    () -> rollForTurn(stage, controller, null, myPlayer[0], online));
        });

        stage.setScene(scene);
        stage.sizeToScene();
        stage.setResizable(false);

        prepareTurn(stage, controller, myPlayer[0], online);

        stage.show();
        Platform.runLater(root::requestFocus);
    }

    public void restartGame() {
        if (activeController == null || !activeController.isGameOver()) {
            return;
        }

        turnTimer.stop();
        activeController.resetGame();
        prepareTurn(window, activeController,
                activeController.getLocalPlayer(), activeSettings.online());
        if (activeSettings.online()) {
            sendState(activeClient, activeController);
        }
        window.getScene().getRoot().requestFocus();
    }

    private void closeClient() {
        if (activeClient != null) {
            activeClient.close();
            activeClient = null;
        }
    }

    private void prepareTurn(
            Stage stage,
            BoardController controller,
            int myPlayer,
            boolean online) {

        dice.reset();

        controller.beginTurn(0, 0);

        controller.setRollAvailable(
                !online || myPlayer == controller.getCurrentPlayer());

        controller.showTurnBanner();

        updateTurnTimer(stage, controller, activeClient, myPlayer, online, true);

        updateTitle(stage, controller);
        bot.schedule(controller, dice::hasRolled,
                () -> rollForTurn(stage, controller, null, myPlayer, online));
    }

    private void updateTurnTimer(
            Stage stage,
            BoardController controller,
            Client client,
            int myPlayer,
            boolean online,
            boolean newTurn) {

        boolean timedHumanTurn = timedTurnSeconds > 0
                && !controller.isBotTurn()
                && !controller.isGameOver()
                && (!online || myPlayer == controller.getCurrentPlayer());

        if (!timedHumanTurn) {
            turnTimer.stop();
            timerPlayer = 0;
            controller.showTurnSeconds(-1);
            return;
        }
        if (!newTurn && timerPlayer == controller.getCurrentPlayer()) {
            return;
        }

        timerPlayer = controller.getCurrentPlayer();
        turnTimer.start(timedTurnSeconds, controller::showTurnSeconds, () -> {
            int expiredPlayer = controller.getCurrentPlayer();
            controller.beginTurn(0, 0);
            controller.advanceTurn();
            prepareTurn(stage, controller, myPlayer, online);
            controller.showBanner("Player " + expiredPlayer + " ran out of time.");
            if (online) {
                sendState(client, controller);
            }
        });
    }

    private void rollForTurn(
            Stage stage,
            BoardController controller,
            Client client,
            int myPlayer,
            boolean online) {

        if ((online && myPlayer != controller.getCurrentPlayer())
                || dice.hasRolled()
                || controller.isGameOver()) {
            return;
        }

        dice.roll();

        controller.setRollAvailable(false);

        int a = dice.getValueA();
        int b = dice.getValueB();

        controller.showRoll(face(a), face(b));

        if (dice.bothStars()) {
            int skippedPlayer = controller.getCurrentPlayer();

            controller.advanceTurn();

            prepareTurn(stage, controller, myPlayer, online);

            controller.showBanner(
                    "Player " + skippedPlayer
                            + " rolled double stars! Turn skipped!");

        } else {
            int moves = Math.max(0, a) + Math.max(0, b);
            int shifts = Math.max(0, -a) + Math.max(0, -b);

            controller.beginTurn(moves, shifts);

            if (controller.isTurnComplete()) {
                controller.advanceTurn();
                prepareTurn(stage, controller, myPlayer, online);
            } else {
                updateTitle(stage, controller);
            }
        }

        if (online) {
            sendState(client, controller);
        }
        bot.schedule(controller, dice::hasRolled,
                () -> rollForTurn(stage, controller, null, myPlayer, online));
    }

    private void sendState(Client client, BoardController controller) {
        if (client == null) {
            return;
        }

        client.sendMessage(controller.createNetworkState(
                dice.getValueA(),
                dice.getValueB(),
                dice.hasRolled()));
    }

    private static String face(int value) {
        return diceCycle2.isStar(value)
                ? "*".repeat(-value)
                : Integer.toString(value);
    }

    private void updateTitle(Stage stage, BoardController controller) {
        String title = "Minotaur's Maze - Player "
                + controller.getCurrentPlayer();

        if (controller.isGameOver()) {
            turnTimer.stop();
            controller.showTurnSeconds(-1);
            controller.showWin();
            stage.setTitle(title + " wins!");

        } else if (!dice.hasRolled()) {
            stage.setTitle(title + "'s turn | Roll the dice");

        } else {
            stage.setTitle(title + "'s turn | Rolled "
                    + face(dice.getValueA())
                    + " + "
                    + face(dice.getValueB())
                    + " | Moves left: "
                    + controller.getMovesLeft()
                    + " | Shifts left: "
                    + controller.getShiftsLeft());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}