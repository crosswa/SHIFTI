package app;
import controllers.BoardController;
import controllers.ClassicController;
import controllers.CustomController;
import controllers.MainMenuController;
import controllers.ModeController;
import controllers.OneVOneController;
import controllers.RulesController;
import controllers.TimedController;
import game.Modes;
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
    private final diceCycle2 dice = new diceCycle2();

    @Override
    public void start(Stage stage) throws Exception {
        window = stage;
        window.setTitle("Minotaur's Maze");
        window.setResizable(false);
        showMainMenu();
        window.show();
    }

    public void showPage(String file) throws Exception{
        showMenu(file);
    }
    public void showMainMenu() throws Exception{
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
            // menu.setMain(this);
        } else if (controller instanceof CustomController menu) {
            // menu.setMain(this);
        }

        window.setScene(new Scene(root));
        window.sizeToScene();
    }

    public void showGame(Modes mode) throws Exception {
        showGame(mode, 2);
    }

    public void showGame(Modes mode, int playerCount) throws Exception {
        Stage stage = window;
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/Board.fxml"));

        //new controller selection for different modes
        loader.setControllerFactory(controllerClass -> {
            if (controllerClass == BoardController.class) {
                return new BoardController(mode, playerCount);
            }

            throw new IllegalArgumentException(
                    "Unexpected controller: " + controllerClass.getName()
            );
        });
        //timed and custom isnt set up yet
        if (mode == Modes.Timed || mode == Modes.Custom) {
            throw new UnsupportedOperationException(
                    mode + " is still being implemented");
        }

        Parent root = loader.load();
        BoardController controller = loader.getController();

        Client client = new Client("127.0.0.1", 5000, message -> {
            Platform.runLater(() -> {
                String[] data = message.split("\\|");

                if (data[0].equals("PLAYER") && data.length == 2) {
                    try {
                        int assignedPlayer = Integer.parseInt(data[1]);
                        System.out.println("You are player " + assignedPlayer);
                    } catch (NumberFormatException error) {
                        System.err.println("Invalid player assignment: " + message);
                    }
                }

                // Update STATE to include every piece's position and the selected piece, shifts, row offsets, and shared maze.
                //
                /*
                  if (data[0].equals("STATE")) {
                      int p1row = Integer.parseInt(data[1]);
                      int p1col = Integer.parseInt(data[2]);
                      int p2row = Integer.parseInt(data[3]);
                      int p2col = Integer.parseInt(data[4]);
                      int player = Integer.parseInt(data[5]);
                      int moves = Integer.parseInt(data[6]);
                      int dieA = Integer.parseInt(data[7]);
                      int dieB = Integer.parseInt(data[8]);
                 
                      controller.receiveState(
                              p1row, p1col, p2row, p2col,
                              player, moves, dieA, dieB);
        
                      dice.setValues(dieA, dieB);
                      updateTitle(stage, controller);
                  }
                 
                  The old MOVE message also needs a piece index before its
                  handler can identify which of the four pieces moved.
                 */
            });
        });
        controller.setClient(client);

        Scene scene = new Scene(root);
        scene.setOnKeyPressed(event -> controller.handleKey(event.getCode()));
        controller.setOnRollDice(() -> {
            rollForTurn(stage, controller);
            root.requestFocus();
            // sendState(client, controller)
        });
        controller.setOnAction(() -> {
            if (!controller.isGameOver() && controller.isTurnComplete()) {
                controller.advanceTurn();
                prepareTurn(stage, controller);
            } else {
                updateTitle(stage, controller);
            }
            // sendState(client, controller)
        });

        stage.setScene(scene);
        stage.sizeToScene();
        stage.setResizable(false);
        prepareTurn(stage, controller);
        stage.show();
        root.requestFocus();
    }

    private void prepareTurn(Stage stage, BoardController controller) {
        dice.reset();
        controller.beginTurn(0, 0);
        controller.setRollAvailable(true);
        controller.showTurnBanner();
        updateTitle(stage, controller);
    }

    private void rollForTurn(Stage stage, BoardController controller) {
        if (dice.hasRolled() || controller.isGameOver()) {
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
            prepareTurn(stage, controller);
            controller.showBanner("Player " + skippedPlayer + " rolled double stars! Turn skipped!");
            return;
        }
        int moves = Math.max(0, a) + Math.max(0, b);
        int shifts = Math.max(0, -a) + Math.max(0, -b);
        controller.beginTurn(moves, shifts);
        if (!controller.isTurnComplete()) {
            updateTitle(stage, controller);
        }
        
    }

    /*
    Update one-piece state sender with a full-game snapshot.
    Keep it as an instance method because dice is an instance field.
    
     private void sendState(Client client, BoardController controller) {
        int[] p1 = controller.getPlayerPosition();
        int[] p2 = controller.getPlayer2Position();
     
        String message = "STATE|"
                  + p1[0] + "|" + p1[1] + "|"
                  + p2[0] + "|" + p2[1] + "|"
                  + controller.getCurrentPlayer() + "|"
                  + controller.getMovesLeft() + "|"
                  + dice.getValueA() + "|" + dice.getValueB();
     
          client.sendMessage(message);
     */

    private static String face(int value) {
        return diceCycle2.isStar(value) ? "*".repeat(-value) : Integer.toString(value);
    }

    private void updateTitle(Stage stage, BoardController controller) {
        String title = "Minotaur's Maze - Player " + controller.getCurrentPlayer();
        if (controller.isGameOver()) {
            controller.showWin();
            stage.setTitle(title + " wins!");
        } else if (!dice.hasRolled()) {
            stage.setTitle(title + "'s turn | Roll the dice");
        } else {
            stage.setTitle(title + "'s turn | Rolled "
                    + face(dice.getValueA()) + " + " + face(dice.getValueB())
                    + " | Moves left: " + controller.getMovesLeft()
                    + " | Shifts left: " + controller.getShiftsLeft());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
