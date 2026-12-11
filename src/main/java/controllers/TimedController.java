package controllers;

import app.Main;
import javafx.fxml.FXML;

public class TimedController {
    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void startEasyGame() throws Exception{
        main.showTimedGame(60);
    }
    @FXML
    private void startHardGame() throws Exception{
        main.showTimedGame(30);
    }
    @FXML 
    private void openModesMenu() throws Exception{
        main.showPage("/ModesMenu.fxml");
    }

}
