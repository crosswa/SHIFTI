package controllers;

import app.Main;
import game.GameSettings;
import game.GameSettings.Connection;
import game.Modes;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

public class CustomController {

    @FXML private ToggleButton twoPlayers;
    @FXML private ToggleButton threePlayers;
    @FXML private ToggleButton fourPlayers;
    @FXML private ToggleButton localButton;
    @FXML private ToggleButton onlineButton;
    @FXML private ToggleButton botButton;
    @FXML private ToggleButton onePiece;
    @FXML private ToggleButton twoPieces;
    @FXML private ToggleButton threePieces;
    @FXML private ToggleButton fourPieces;
    @FXML private CheckBox timerCheck;
    @FXML private CheckBox randomCheck;

    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void initialize() {
        ToggleGroup players = new ToggleGroup();
        twoPlayers.setToggleGroup(players);
        threePlayers.setToggleGroup(players);
        fourPlayers.setToggleGroup(players);

        ToggleGroup connection = new ToggleGroup();
        localButton.setToggleGroup(connection);
        onlineButton.setToggleGroup(connection);
        botButton.setToggleGroup(connection);

        ToggleGroup pieces = new ToggleGroup();
        onePiece.setToggleGroup(pieces);
        twoPieces.setToggleGroup(pieces);
        threePieces.setToggleGroup(pieces);
        fourPieces.setToggleGroup(pieces);

        twoPlayers.setSelected(true);
        localButton.setSelected(true);
        fourPieces.setSelected(true);
        randomCheck.setSelected(true);

        connection.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            boolean twoOnly = selected == onlineButton || selected == botButton;
            threePlayers.setDisable(twoOnly);
            fourPlayers.setDisable(twoOnly);
            if (twoOnly) {
                twoPlayers.setSelected(true);
            }
        });
    }

    @FXML
    private void startCustom() throws Exception {
        if (twoPlayers.getToggleGroup().getSelectedToggle() == null
                || localButton.getToggleGroup().getSelectedToggle() == null
                || onePiece.getToggleGroup().getSelectedToggle() == null) {
            new Alert(Alert.AlertType.INFORMATION,
                    "Select a player count, connection, and pieces per player.").showAndWait();
            return;
        }

        int players = Integer.parseInt(
                ((ToggleButton) twoPlayers.getToggleGroup().getSelectedToggle()).getText().trim());
        int pieces = Integer.parseInt(
                ((ToggleButton) onePiece.getToggleGroup().getSelectedToggle()).getText().trim());
        Connection connection = onlineButton.isSelected() ? Connection.ONLINE
                : botButton.isSelected() ? Connection.BOT : Connection.LOCAL;

        main.showGame(new GameSettings(Modes.Custom, players, pieces, connection,
                timerCheck.isSelected() ? 60 : 0, randomCheck.isSelected()));
    }

    @FXML
    private void openModesMenu() throws Exception {
        main.showPage("/ModesMenu.fxml");
    }
}
