package controllers;
import app.Main;
import javafx.application.Platform;
import javafx.fxml.FXML;

public class MainMenuController {

    private Main main;

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void startClassic() throws Exception {
        main.showClassicMenu();
    }

    @FXML
    private void openModes() throws Exception {
        main.showModeMenu();
    }

    @FXML 
    private void openRules() throws Exception {
        main.showRules();
    }

    @FXML
    private void exitGame() {
        Platform.exit();
    }
}