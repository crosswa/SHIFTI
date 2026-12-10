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
        //easy bot, also add timer
    }
    @FXML
    private void startHardGame() throws Exception{
        //hard bot, also add timer
    }
    @FXML 
    private void openModesMenu() throws Exception{
        main.showPage("/ModesMenu.fxml");
    }

}
