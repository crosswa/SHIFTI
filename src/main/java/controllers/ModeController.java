package controllers;

import app.Main;
import javafx.fxml.FXML;

public class ModeController {
    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML 
    private void selectOneVOne() throws Exception {
        main.showPage("/1v1Select.fxml");
    }

    @FXML 
    private void openTimeSelect() throws Exception {
        main.showPage("/TimedSelect.fxml");
    }

    @FXML 
    private void openCustomSelect() throws Exception {
        main.showPage("/CustomSelect.fxml");
    }

    @FXML 
    private void openMainMenu() throws Exception{
        main.showMainMenu();
    }
    
}
