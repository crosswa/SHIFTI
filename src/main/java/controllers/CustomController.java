package controllers;

import app.Main;
import javafx.fxml.FXML;

public class CustomController {

    private Main main;
    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void startCustom() throws Exception{
        //add game mode for start game
    }

    @FXML
    private void openModesMenu() throws Exception{
        main.showPage("/ModesMenu.fxml");
    }
    
}
