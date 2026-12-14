package controllers;
import app.Main;
import game.BoardLayout;
import game.BotPlayer;
import game.GameSettings;
import game.Leaderboard;
import game.Modes;
import game.Piece;
import game.PieceCapture;
import game.Scoreboard;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import network.Client;

public class BoardController {

    private static final int TILE_SIZE = 40;
    private final BoardLayout boardLayout = new BoardLayout();

    @FXML
    private GridPane boardGrid;
    @FXML
    private Label turnBanner;
    @FXML
    private Label turnTimerLabel;
    @FXML
    private BorderPane gameContent;
    @FXML
    private StackPane gameOverScreen;
    @FXML
    private Label gameOverTitle;
    @FXML
    private Label gameOverMessage;
    @FXML
    private Label scoreboardLabel;
    @FXML
    private Label gameOverScores;

    private Main main;
    @FXML
    private Button rollDiceButton;

    private SequentialTransition turnBannerAnimation;

    private final ImageView[][] tiles = new ImageView[BoardLayout.ROWS][BoardLayout.COLS];
    private final Button[][] shiftButtons = new Button[BoardLayout.ROWS][2];

    private Image path;
    private Image water;
  
    private int currentPlayer = 1; 
    private int capturingPlayer;
    private final int players;

    private final BotPlayer bot = new BotPlayer();
    private final GameSettings settings;
    private int localPlayer;
    private final int playerPieces;

    private final Piece[][] pieces;
    private final ImageView[][] sprites;
    private final Scoreboard scoreboard;

    private int selectedPieceIndex = -1;
    private boolean selectionLocked = false;
    private boolean gameOver;
    private int movesLeft;
    private int shiftsLeft;
    private Runnable onAction = () -> {};

    // *** CONSTRUCTORS ***
    public BoardController() {
        this(Modes.Classic, 2);
    }

    public BoardController(Modes mode) {
        this(mode, 2);
    }

    public BoardController(Modes mode, int playerCount) {
        this(GameSettings.forMode(mode, playerCount, false, 0));
    }

    public BoardController(GameSettings settings) {
        this.settings = settings;
        this.players = settings.playerCount();
        this.playerPieces = settings.piecesPerPlayer();
        this.pieces = new Piece[players][playerPieces];
        this.sprites = new ImageView[players][playerPieces];
        String[] names = new String[players];
        for (int i = 0; i < players; i++) {
            names[i] = "Player " + (i + 1);
        }
        if (settings.usesBot()) {
            names[1] = "Bot";
        }
        this.scoreboard = new Scoreboard(names, Leaderboard.load());
    }

    public Scoreboard getScoreboard() {
        return scoreboard;
    }

    private void updateScoreboard() {
        if (scoreboardLabel != null) {
            scoreboardLabel.setText(scoreboard.summary());
        }
    }

    // *** BOARD BUILDING ***
    @FXML
    public void initialize() {
        PauseTransition hold = new PauseTransition(Duration.seconds(2));
        FadeTransition fade = new FadeTransition(Duration.millis(500), turnBanner);
        fade.setFromValue(1);
        fade.setToValue(0);
        turnBannerAnimation = new SequentialTransition(hold, fade);
        turnBannerAnimation.setOnFinished(event -> turnBanner.setVisible(false));

        boardLayout.createBoard(players, settings.randomizeBoard());
        path = loadImage("path.png");
        water = loadImage("water.png");

        createCells();
        for (BoardLayout.Door door : BoardLayout.DOORS) {
            addDoor(door);
        }

        createPieces();
        for(int i = 0; i< players ; i++) {
            int player= i;
            Image image = loadImage("player" + (player + 1) + ".png");
            for (int j = 0; j < playerPieces; j++) {
                int pc = j;
                ImageView sprite = makeView(image);
                sprite.setMouseTransparent(false);
                sprite.setPickOnBounds(true);

                sprite.setOnMouseClicked(event -> {
                    selectPiece(player, pc);
                    event.consume();
                });

                sprites[player][pc] = sprite;
                boardGrid.getChildren().add(sprite);
            }
        }
        drawBoard();
    }

    private Image loadImage(String filename) {
        var url = getClass().getResource("/images/" + filename);
        if (url == null) {
            throw new IllegalStateException("Missing image: /images/" + filename);
        }
        return new Image(url.toExternalForm());
    }

    private void createCells() {
        for (int row = 0; row < BoardLayout.ROWS; row++) {
            for (int col = 0; col < BoardLayout.COLS; col++) {
                if (BoardLayout.doorAt(row, col) != null) {
                    continue;
                }
                ImageView tile = makeView(water);
                if (!BoardLayout.isPlayable(row, col)) {
                    tile.setOpacity(0.55);
                }
                tiles[row][col] = tile;
                boardGrid.add(tile, col + 1, row);
            }
        }

        Image leftArrow = loadImage("shift-left.png");
        Image rightArrow = loadImage("shift-right.png");
        for (int row = BoardLayout.FIRST_PLAYABLE_ROW; row <= BoardLayout.LAST_PLAYABLE_ROW; row++) {
            shiftButtons[row][0] = addShiftButton(row, -1, 0, leftArrow);
            shiftButtons[row][1] = addShiftButton(row, 1, BoardLayout.COLS + 1, rightArrow);
        }
    }

    private void createPieces() {
        for (int player = 0; player < players; player++) {
            BoardLayout.Door home = BoardLayout.homeFor(player + 1);
            pieces[player][0] = new Piece(home.entranceRow(), home.entranceCol());

            int pieceIndex = 1;

            for (int row = home.row(); row < home.row() + BoardLayout.Door.SIZE; row++) {
                for (int col = home.col(); col < home.col() + BoardLayout.Door.SIZE; col++) {
                    if (home.isEntrance(row, col) || pieceIndex >= playerPieces) {
                        continue;
                    }
                    
                    pieces[player][pieceIndex] = new Piece(row, col);
                    pieceIndex++;
                }
            }
        }
    }

    private Button addShiftButton(int row, int direction, int gridCol, Image image) {
        ImageView arrow = makeView(image);
        arrow.setFitWidth(TILE_SIZE - 8);
        arrow.setFitHeight(TILE_SIZE - 8);
        arrow.setPreserveRatio(true);

        Button button = new Button("", arrow);
        button.setPrefSize(TILE_SIZE, TILE_SIZE);
        button.setPadding(Insets.EMPTY);
        button.setStyle("-fx-background-color: transparent;");
        button.setFocusTraversable(false);
        button.setAccessibleText("Shift row " + row + (direction < 0 ? " left" : " right"));
        button.setOnAction(event -> {
            if (canUseHumanControls()) {
                requestShift(row, direction);
            }
        });
        boardGrid.add(button, gridCol, row);
        return button;
    }

    private ImageView makeView(Image image) {
        ImageView view = new ImageView(image);
        view.setFitWidth(TILE_SIZE);
        view.setFitHeight(TILE_SIZE);
        view.setSmooth(false);
        view.setMouseTransparent(true);
        return view;
    }

    private void addDoor(BoardLayout.Door door) {
        GridPane artwork = new GridPane();
        artwork.add(makeView(loadImage(door.color() + "TL.png")), 0, 0);
        artwork.add(makeView(loadImage(door.color() + "TR.png")), 1, 0);
        artwork.add(makeView(loadImage(door.color() + "BL.png")), 0, 1);
        artwork.add(makeView(loadImage(door.color() + "BR.png")), 1, 1);
        artwork.setMouseTransparent(true);
        boardGrid.add(artwork, door.col() + 1, door.row(), BoardLayout.Door.SIZE, BoardLayout.Door.SIZE);
    }

    private void drawBoard() {
        // tiles
        for (int row = 0; row < BoardLayout.ROWS; row++) {
            for (int col = 0; col < BoardLayout.COLS; col++) {
                if (tiles[row][col] != null) {
                    tiles[row][col].setImage(boardLayout.tileAt(row, col) == 'S' ? path : water);
                }
            }
        }
        // sprites
        for (int i = 0; i < players; i++) {
            for (int j = 0; j < playerPieces; j++) {
                Piece piece = pieces[i][j];
                ImageView sprite = sprites[i][j];

                GridPane.setConstraints(sprite, piece.getCol() + 1, piece.getRow());

                boolean selected = i == currentPlayer - 1
                                && j == selectedPieceIndex
                                && !gameOver;

                // selected sprite is highlighted
                sprite.setEffect(
                        selected ? new DropShadow(12, Color.GOLD): null
                );
            }
        }
        updateShiftButtons();
        updateScoreboard();
        gameContent.setDisable(gameOver);
        gameOverScreen.setVisible(gameOver);
        gameOverScreen.setManaged(gameOver);
        if (gameOver) {
            showWin();
        }
    }

    private void selectPiece(int player, int piece) {
        if (!canUseHumanControls() || gameOver || movesLeft <= 0 || selectionLocked) {
            return;
        }

        if (player != currentPlayer - 1) {
            return;
        }

        selectedPieceIndex = piece;
        drawBoard();

        // Return keyboard focus after clicking a sprite.
        boardGrid.getScene().getRoot().requestFocus();
    }

    // *** LOGIC BEHIND BOARD ***

    private void updateShiftButtons() {
        boolean show = !gameOver && shiftsLeft > 0;
        for (int row = BoardLayout.FIRST_PLAYABLE_ROW; row <= BoardLayout.LAST_PLAYABLE_ROW; row++) {
            shiftButtons[row][0].setVisible(show);
            shiftButtons[row][1].setVisible(show);
            shiftButtons[row][0].setDisable(!show || !canUseHumanControls() || !canRequestShift(row, -1));
            shiftButtons[row][1].setDisable(!show || !canUseHumanControls() || !canRequestShift(row, 1));
        }
    }

    private boolean ridesSlider(Piece piece, int row) {
        return piece.getRow() == row && boardLayout.isShiftableTile(row, piece.getCol());
    }

    private boolean canRequestShift(int row, int amount) {
        if (!boardLayout.canShift(row, amount)) {
            return false;
        }
        for (Piece[] p : pieces) {
            for (Piece piece : p) {
                if (ridesSlider(piece, row)
                        && !boardLayout.isShiftableTile(
                                row, piece.getCol() + amount)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void requestShift(int row, int amount) {
        if (gameOver || shiftsLeft == 0 || !canRequestShift(row, amount)) {
            return;
        }

        boardLayout.shiftSlider(row, amount);
        for (Piece[] p : pieces) {
            for (Piece piece : p) {
                if (ridesSlider(piece, row)) {
                piece.moveTo(row, piece.getCol() + amount);
                }
            }
        }
        shiftsLeft--;
        drawBoard();
        onAction.run();
    }

    public void handleKey(KeyCode key) {
        if (!canUseHumanControls()) {
            return;
        }
        int rowChange = 0;
        int colChange = 0;
        switch (key) {
            case UP -> rowChange--;
            case DOWN -> rowChange++;
            case LEFT -> colChange--;
            case RIGHT -> colChange++;
            default -> { return; }
        }
        moveSelectedPiece(rowChange, colChange);
    }

    private void moveSelectedPiece(int rowChange, int colChange) {
        if (gameOver || movesLeft <= 0 || selectedPieceIndex < 0) {
            return;
        }
        Piece piece = pieces[currentPlayer - 1][selectedPieceIndex];
        int newRow = piece.getRow() + rowChange;
        int newCol = piece.getCol() + colChange;
        if (!boardLayout.canEnter(
            piece,
            currentPlayer,
            pieces[currentPlayer - 1],
            newRow,
            newCol)) {
            return;
        }

        piece.moveTo(newRow, newCol);
        movesLeft--;
        selectionLocked = true; // locks the home door after the piece has been moved

        boolean captured = false;
        if (piece.isWin(currentPlayer)) {
            gameOver = true;
            scoreboard.recordWin(currentPlayer);
        } else {
            for (int opponent = 0; opponent < players; opponent++) {
                if (opponent != currentPlayer - 1) {
                    for (Piece other : pieces[opponent]) {
                        if (PieceCapture.capture(piece, other)) {
                            captured = true;
                            scoreboard.recordCapture(currentPlayer);
                        }
                    }
                }
            }
            if (captured) {
                capturingPlayer = currentPlayer;
            }
        }

        drawBoard();
        onAction.run();

        if (captured) {
            showCapture();
        }
    }

    public void setLocalPlayer(int player) {
        localPlayer = player;
        updateShiftButtons();
    }

    private boolean canUseHumanControls() {
        return !isBotTurn()
                && (!settings.online() || localPlayer == currentPlayer);
    }

    public boolean isBotTurn() {
        return settings.usesBot() && currentPlayer == 2;
    }

    // Apply one action through the same rules used by human input.
    public void playBotAction() {
        if (!isBotTurn() || gameOver) {
            return;
        }

        if (movesLeft > 0) {
            for (int index = 0; index < playerPieces; index++) {
                if (selectionLocked && index != selectedPieceIndex) {
                    continue;
                }
                BotPlayer.Move move = bot.chooseMove(
                        boardLayout, pieces[1][index], 2, pieces[1]);
                if (move != null) {
                    selectedPieceIndex = index;
                    moveSelectedPiece(move.rowChange(), move.colChange());
                    return;
                }
            }
        }

        if (shiftsLeft > 0) {
            BotPlayer.Shift shift = bot.chooseShift(this::canRequestShift);
            if (shift != null) {
                requestShift(shift.row(), shift.amount());
                return;
            }
        }

        // Neither budget has an available action, so pass the blocked turn.
        beginTurn(0, 0);
        onAction.run();
    }

    public void showTurnSeconds(int seconds) {
        turnTimerLabel.setVisible(seconds >= 0);
        turnTimerLabel.setManaged(seconds >= 0);
        turnTimerLabel.setText(seconds >= 0 ? "Time left: " + seconds + "s" : "");
    }

    public void setOnRollDice(Runnable rollDice) {
        rollDiceButton.setOnAction(event -> rollDice.run());
    }

    public void setRollAvailable(boolean available) {
        rollDiceButton.setDisable(!available || !canUseHumanControls());
    }

    public void setOnAction(Runnable onAction) {
        this.onAction = onAction;
    }

    public void beginTurn(int moves, int shifts) {
        movesLeft = moves;
        shiftsLeft = shifts;

        selectedPieceIndex = -1;
        selectionLocked = false;

        drawBoard();
    }

    public boolean isTurnComplete() {
        if (shiftsLeft > 0) {
            return false;
        }
        if (movesLeft == 0) {
            return true;
        }

        Piece[] playerPcs = pieces[currentPlayer - 1];

        if (selectionLocked) {
            return !boardLayout.hasLegalMove(
                    playerPcs[selectedPieceIndex],
                    currentPlayer,
                    playerPcs
            );
        }

        for (Piece piece : playerPcs) {
            if (boardLayout.hasLegalMove(piece, currentPlayer, playerPcs)) {
                return false;
            }
        }
        return true;
    }

    public void advanceTurn() {
        currentPlayer++;
        
        if(currentPlayer>players){
            currentPlayer= 1;
        }
    }

    // *** BANNER DISPLAY ***
    public void showBanner(String message) {
        turnBannerAnimation.stop();
        turnBanner.setText(message);
        turnBanner.setOpacity(1);
        turnBanner.setVisible(true);
        turnBannerAnimation.playFromStart();
    }

    public void showTurnBanner() {
        showBanner("Player " + currentPlayer + "’s turn");
    }
    public void showRoll(String a, String b) {
        showBanner("Roll: " + a + " + " + b);
    }

    public void showSelect (){
        showBanner("Select a piece to move.");
    }

    public void showCapture(){
        showBanner("Player " + capturingPlayer + " captured an opponent's piece!");

        if (currentPlayer != capturingPlayer) {
            showTurnBanner();
        }
            
    }
    public void showWin() {
        turnBannerAnimation.stop();
        turnBanner.setVisible(false);
        showTurnSeconds(-1);
        rollDiceButton.setDisable(true);

        String result = "Player " + currentPlayer + " won!";
        if (settings.online() && localPlayer > 0) {
            result = localPlayer == currentPlayer ? "You won!" : "You lost!";
        } else if (settings.usesBot()) {
            result = currentPlayer == 1 ? "You won!" : "You lost!";
        }

        gameOverTitle.setText(result);
        gameOverMessage.setText("Player " + currentPlayer + " escaped the maze!");
        StringBuilder scores = new StringBuilder("Scoreboard (wins / captures)");
        for (int player = 1; player <= players; player++) {
            scores.append("\n").append(scoreboard.getName(player))
                    .append(":  ").append(scoreboard.getWins(player))
                    .append(" / ").append(scoreboard.getCaptures(player));
        }
        if (gameOverScores != null) {
            gameOverScores.setText(scores.toString());
        }
        gameContent.setDisable(true);
        gameOverScreen.setManaged(true);
        gameOverScreen.setVisible(true);
        gameOverScreen.toFront();
    }

    public void setMain(Main main) {
        this.main = main;
    }

    @FXML
    private void tryAgain() {
        main.restartGame();
    }

    @FXML
    private void openMainMenu() throws Exception {
        main.showMainMenu();
    }

    @FXML
    private void exitGame() {
        Platform.exit();
    }

    public int getLocalPlayer() {
        return localPlayer;
    }

    public void resetGame() {
        boardLayout.createBoard(players, settings.randomizeBoard());
        createPieces();
        currentPlayer = 1;
        capturingPlayer = 0;
        gameOver = false;
        scoreboard.startNewRound();
        beginTurn(0, 0);
    }

    // *** HELPERS ***
    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public int getOppPlayer() {
        if (currentPlayer==1){
            return 2;
        }
        else {
            return 1;
        }
    }

    public int getMovesLeft() {
        return movesLeft;
    }

    public int getShiftsLeft() {
        return shiftsLeft;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    // *** NETWORKING ***

    private Client client;

    public void setClient(Client client) {
        this.client = client;
    }

    // Creates one complete snapshot so both windows use the same game state.
    public String createNetworkState(
        int dieA,
        int dieB,
        boolean rolled) {

        StringBuilder message = new StringBuilder("STATE");

        message.append("|").append(currentPlayer)
                .append("|").append(movesLeft)
                .append("|").append(shiftsLeft)
                .append("|").append(dieA)
                .append("|").append(dieB)
                .append("|").append(rolled)
                .append("|").append(gameOver)
                .append("|").append(selectedPieceIndex)
                .append("|").append(selectionLocked);

        for (String row : boardLayout.getBoardRows()) {
            message.append("|").append(row);
        }

        message.append("|");

        int[] offsets = boardLayout.getShiftOffsets();

        for (int i = 0; i < offsets.length; i++) {
            if (i > 0) {
                message.append(",");
            }

            message.append(offsets[i]);
        }

        for (int player = 0; player < players; player++) {
            for (int piece = 0; piece < playerPieces; piece++) {
                message.append("|")
                        .append(pieces[player][piece].getRow())
                        .append("|")
                        .append(pieces[player][piece].getCol());
            }
        }

        //This round's captures, so the other window's scoreboard stays in step.
        for (int player = 1; player <= players; player++) {
            message.append("|").append(scoreboard.getRoundCaptures(player));
        }

        return message.toString();
    }

    // Applies a complete snapshot received from the other player.
    public void receiveState(String[] data) {
        int expectedLength =
                26 + players * playerPieces * 2 + players;

        if (data.length != expectedLength
                || !"STATE".equals(data[0])) {

            System.err.println(
                    "Invalid STATE message. Fields: " + data.length);

            return;
        }

        try {
            int newPlayer = Integer.parseInt(data[1]);
            int newMoves = Integer.parseInt(data[2]);
            int newShifts = Integer.parseInt(data[3]);
            int newSelectedPiece = Integer.parseInt(data[8]);

            boolean newGameOver =
                    Boolean.parseBoolean(data[7]);

            boolean newSelectionLocked =
                    Boolean.parseBoolean(data[9]);

            if (newPlayer < 1
                    || newPlayer > players
                    || newMoves < 0
                    || newShifts < 0
                    || newSelectedPiece < -1
                    || newSelectedPiece >= playerPieces) {

                System.err.println("Invalid values in STATE message.");
                return;
            }

            String[] rows = new String[BoardLayout.ROWS];

            for (int row = 0; row < BoardLayout.ROWS; row++) {
                rows[row] = data[10 + row];
            }

            String[] offsetStrings = data[25].split(",");
            int[] offsets = new int[offsetStrings.length];

            for (int i = 0; i < offsets.length; i++) {
                offsets[i] = Integer.parseInt(offsetStrings[i]);
            }

            boardLayout.setBoardState(rows, offsets);

            int field = 26;

            for (int player = 0; player < players; player++) {
                for (int piece = 0; piece < playerPieces; piece++) {
                    int row = Integer.parseInt(data[field++]);
                    int col = Integer.parseInt(data[field++]);

                    pieces[player][piece].moveTo(row, col);
                }
            }

            int[] reportedCaptures = new int[players];
            for (int player = 0; player < players; player++) {
                reportedCaptures[player] = Integer.parseInt(data[field++]);
            }
            if (gameOver && !newGameOver) {
                scoreboard.startNewRound();
            }
            scoreboard.syncRoundCaptures(reportedCaptures);
            if (!gameOver && newGameOver) {
                scoreboard.recordWin(newPlayer);
            }

            currentPlayer = newPlayer;
            movesLeft = newMoves;
            shiftsLeft = newShifts;
            selectedPieceIndex = newSelectedPiece;
            selectionLocked = newSelectionLocked;
            gameOver = newGameOver;

            drawBoard();

        } catch (RuntimeException error) {
            System.err.println(
                    "Could not apply STATE message: "
                            + error.getMessage());
        }
    }
}