package controllers;

import app.Main;
import game.Modes;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

public class ClassicController {
    @FXML
    private ToggleButton twoPlayersButton;

    @FXML
    private ToggleButton threePlayersButton;

    @FXML
    private ToggleButton fourPlayersButton;

    private Main main;
    public void setMain(Main main) {
        this.main = main;
    }
    
    @FXML
    private void initialize() {
        ToggleGroup playerGroup = new ToggleGroup();

        twoPlayersButton.setToggleGroup(playerGroup);
        threePlayersButton.setToggleGroup(playerGroup);
        fourPlayersButton.setToggleGroup(playerGroup);

        twoPlayersButton.setSelected(true);
    }

    @FXML
    private void openMainMenu() throws Exception {
        main.showMainMenu();
    }

    @FXML
    private void startGame() throws Exception {
        int selectedPlayerCount;

        if (twoPlayersButton.isSelected()) {
            selectedPlayerCount = 2;
        } else if (threePlayersButton.isSelected()) {
            selectedPlayerCount = 3;
        } else if (fourPlayersButton.isSelected()) {
            selectedPlayerCount = 4;
        } else {
            return;
        }

        main.showGame(Modes.Classic, selectedPlayerCount);
    }

}
