package controllers;

import app.Main;
import game.Modes;
import javafx.fxml.FXML;

public class ClassicController {

    private Main main;
    

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void openMainMenu() throws Exception {
        main.showMainMenu();
    }

    @FXML 
    private void startGame() throws Exception{
        main.showGame(Modes.Classic);
    }
}
