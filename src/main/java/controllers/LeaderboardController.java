package controllers;

import java.util.List;
import java.util.Optional;

import app.Main;
import game.Leaderboard;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Font;

public class LeaderboardController {

    @FXML
    private GridPane leaderboardGrid;

    private Main main;
    private final Leaderboard leaderboard = Leaderboard.load();

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    public void initialize() {
        showScores();
    }

    private void showScores() {
        leaderboardGrid.getChildren().clear();
        addRow(0, "Rank", "Player", "Wins", "Captures", true);

        List<String> names = leaderboard.getNames();
        if (names.isEmpty()) {
            leaderboardGrid.add(cell("No games played yet.", false), 0, 1, 4, 1);
            return;
        }
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            addRow(i + 1, "#" + (i + 1), name,
                    String.valueOf(leaderboard.getWins(name)),
                    String.valueOf(leaderboard.getCaptures(name)), false);
        }
    }

    private void addRow(int row, String rank, String name, String wins, String captures, boolean header) {
        leaderboardGrid.add(cell(rank, header), 0, row);
        leaderboardGrid.add(cell(name, header), 1, row);
        leaderboardGrid.add(cell(wins, header), 2, row);
        leaderboardGrid.add(cell(captures, header), 3, row);
    }

    private Label cell(String text, boolean header) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: white;");
        if (header) {
            label.setFont(Font.font("DIN Alternate Bold", 16));
            label.setUnderline(true);
        } else {
            label.setFont(Font.font("DIN Alternate Bold", 14));
        }
        return label;
    }

    @FXML
    private void resetLeaderboard() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Clear all saved wins and captures?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        Optional<ButtonType> choice = confirm.showAndWait();
        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            leaderboard.reset();
            showScores();
        }
    }

    @FXML
    private void openMainMenu() throws Exception {
        main.showMainMenu();
    }
}
