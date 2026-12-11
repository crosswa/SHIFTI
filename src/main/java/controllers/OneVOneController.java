package controllers;

import app.Main;
import game.Modes;
import javafx.fxml.FXML;

public class OneVOneController {
    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void startGame() throws Exception{
        main.showGame(Modes.OneVOne, 2, false);
    }

    @FXML
    private void startOnlineGame() throws Exception {
        main.showGame(Modes.OneVOne, 2, true);
    }

    @FXML 
    private void openModesMenu() throws Exception {
        main.showPage("/ModesMenu.fxml");
    }
}
