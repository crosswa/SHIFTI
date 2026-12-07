package controllers;

import app.Main;
import javafx.fxml.FXML;

public class RulesController {

    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void openMainMenu() throws Exception {
        main.showMainMenu();
    }
}
