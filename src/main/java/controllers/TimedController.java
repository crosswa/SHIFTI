package controllers;

import app.Main;
import game.Modes;
import javafx.fxml.FXML;

public class TimedController {
    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void startEasyGame() throws Exception{
        main.showGame(Modes.Timed, 2, false);
    }
    @FXML
    private void startHardGame() throws Exception{
        main.showGame(Modes.Timed, 2, false);
    }
    @FXML 
    private void openModesMenu() throws Exception{
        main.showPage("/ModesMenu.fxml");
    }

}
