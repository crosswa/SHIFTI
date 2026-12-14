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
        main.showPage("/ClassicSelect.fxml");
    }

    @FXML
    private void openModes() throws Exception {
        main.showPage("/ModesMenu.fxml");
    }

    @FXML 
    private void openRules() throws Exception {
        main.showPage("/RulesMenu.fxml");
    }

    @FXML
    private void openLeaderboard() throws Exception {
        main.showPage("/LeaderboardMenu.fxml");
    }

    @FXML
    private void exitGame() {
        Platform.exit();
    }
}