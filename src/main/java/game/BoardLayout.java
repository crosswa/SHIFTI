package game;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class BoardLayout {

    private static final int RANDOM_SWAP_ATTEMPTS = 30;
    private static final int[][] NEIGHBORS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    private record Cell(int row, int col) {}

    public static final int ROWS = 15;
    public static final int COLS = 13;
    public static final int FIRST_PLAYABLE_ROW = 1;
    public static final int LAST_PLAYABLE_ROW = ROWS - 2;
    public static final int PLAYABLE_ROWS = LAST_PLAYABLE_ROW - FIRST_PLAYABLE_ROW + 1;
    public static final int PLAYABLE_COLS = COLS;

    public record Door(String color, int row, int col, int entranceRow, int entranceCol) {
        public static final int SIZE = 2;

        public boolean covers(int tileRow, int tileCol) {
            return tileRow >= row && tileRow < row + SIZE
                    && tileCol >= col && tileCol < col + SIZE;
        }

        public boolean isEntrance(int tileRow, int tileCol) {
            return tileRow == entranceRow && tileCol == entranceCol;
        }
    }

    private static final int BOTTOM_DOOR_ROW = LAST_PLAYABLE_ROW - Door.SIZE + 1;
    private static final int RIGHT_DOOR_COL = COLS - Door.SIZE;

    public static final Door GREEN = new Door("green", FIRST_PLAYABLE_ROW, 0, FIRST_PLAYABLE_ROW, 1);
    public static final Door TEAL = new Door("teal", FIRST_PLAYABLE_ROW, RIGHT_DOOR_COL, FIRST_PLAYABLE_ROW + 1, RIGHT_DOOR_COL);
    public static final Door RED = new Door("red", BOTTOM_DOOR_ROW, 0, BOTTOM_DOOR_ROW, 1);
    public static final Door YELLOW = new Door("yellow", BOTTOM_DOOR_ROW, RIGHT_DOOR_COL, BOTTOM_DOOR_ROW, COLS - 1);
    public static final List<Door> DOORS = List.of(GREEN, TEAL, RED, YELLOW);

    private final BoardShift boardShift = new BoardShift();

    // S = stone, W = water. the doors are defined independently.
    public static final String[] DEFAULT = {
        "SSWWSSSWWSSSS", // row 0: top buffer
        "SSSSWWWWWWWSS",
        "SSWSSSSSSSSSS",
        "WWWWWWSWWWWWS",
        "SSWWWWSWWWWWS",
        "SSSWWWSWWSWWW",
        "WSSSSSSSSSSSS",
        "SSSSWWSWWSWWW",
        "WWSSWWWWWWWWS",
        "SSSSWWWWWWWWW",
        "SWWWSSSSSSSSS",
        "SSSSWWWWWWWWS",
        "SSWSWWWWWWWSS",
        "SSSWWWWWWWWSS",
        "SSSWWSWSWSWSS"  // row 14: bottom buffer
    };

    private String[] board = DEFAULT.clone();

    // board randomizer -> uses array lists to store random locations for the stones/water
    public String[] createBoard() {
        return createBoard(2);
    }

    public String[] createBoard(int playerCount) {
        return createBoard(playerCount, true);
    }

    public String[] createBoard(int playerCount, boolean randomize) {
        if (playerCount < 2 || playerCount > 4) {
            throw new IllegalArgumentException("Player count must be between 2 and 4");
        }

        char[][] randomBoard = new char[ROWS][];
        List<Cell> stones = new ArrayList<>();
        List<Cell> water = new ArrayList<>();

        for (int row = 0; row < ROWS; row++) {
            randomBoard[row] = DEFAULT[row].toCharArray();
            // This joins the green/yellow route in the default maze.
            if (playerCount > 2 && row == 9) {
                randomBoard[row][4] = 'S';
            }
            for (int col = 0; col < COLS; col++) {
                if (isShiftableTile(row, col)) {
                    List<Cell> cells = randomBoard[row][col] == 'S' ? stones : water;
                    cells.add(new Cell(row, col));
                }
            }
        }

        if (!hasOpeningRoutes(randomBoard, playerCount)) {
            throw new IllegalStateException("DEFAULT needs an opening route for every active player");
        }

        var random = ThreadLocalRandom.current();
        int swapAttempts = randomize ? RANDOM_SWAP_ATTEMPTS : 0;
        for (int attempt = 0; attempt < swapAttempts
                && !stones.isEmpty() && !water.isEmpty(); attempt++) {
            int stoneIndex = random.nextInt(stones.size());
            int waterIndex = random.nextInt(water.size());
            Cell stone = stones.get(stoneIndex);
            Cell wet = water.get(waterIndex);
            randomBoard[stone.row()][stone.col()] = 'W';
            randomBoard[wet.row()][wet.col()] = 'S';

            if (hasOpeningRoutes(randomBoard, playerCount)) {
                stones.set(stoneIndex, wet);
                water.set(waterIndex, stone);
            } else {
                randomBoard[stone.row()][stone.col()] = 'S';
                randomBoard[wet.row()][wet.col()] = 'W';
            }
        }

        for (int row = 0; row < ROWS; row++) {
            board[row] = new String(randomBoard[row]);
        }
        boardShift.resetOffsets();
        return board.clone();
    }

    // Check each active player's own start and goal, keeping other doors blocked.
    private boolean hasOpeningRoutes(char[][] candidate, int playerCount) {
        for (int player = 1; player <= playerCount; player++) {
            if (!hasOpeningRoute(candidate, homeFor(player), Piece.goalFor(player))) {
                return false;
            }
        }
        return true;
    }

    private boolean hasOpeningRoute(char[][] candidate, Door start, Door goal) {
        boolean[][] visited = new boolean[ROWS][COLS];
        ArrayDeque<Cell> pending = new ArrayDeque<>();
        pending.add(new Cell(start.entranceRow(), start.entranceCol()));
        visited[start.entranceRow()][start.entranceCol()] = true;

        while (!pending.isEmpty()) {
            Cell cell = pending.removeFirst();
            for (int[] direction : NEIGHBORS) {
                int row = cell.row() + direction[0];
                int col = cell.col() + direction[1];
                if (goal.isEntrance(row, col)) {
                    return true;
                }
                if (isShiftableTile(row, col) && !visited[row][col] && candidate[row][col] == 'S') {
                    visited[row][col] = true;
                    pending.addLast(new Cell(row, col));
                }
            }
        }
        return false;
    }

    public static boolean isPlayable(int row, int col) {
        return row >= FIRST_PLAYABLE_ROW && row <= LAST_PLAYABLE_ROW
                && col >= 0 && col < COLS;
    }

    public static Door homeFor(int player) {
        return switch (player) {
            case 1 -> RED;
            case 2 -> TEAL;
            case 3 -> YELLOW;
            case 4 -> GREEN;
            default -> throw new IllegalArgumentException("Unknown player: " + player);
        };
    }

    public static Door doorAt(int row, int col) {
        for (Door door : DOORS) {
            if (door.covers(row, col)) {
                return door;
            }
        }
        return null;
    }

    public boolean isShiftableTile(int row, int col) {
        return isPlayable(row, col) && doorAt(row, col) == null;
    }

    public char tileAt(int row, int col) {
        if (!isShiftableTile(row, col)) {
            return board[row].charAt(col);
        }

        int slider = BoardShift.sliderForRow(row);
        int displacement = boardShift.getOffset(slider) - BoardShift.START_OFFSET;
        int sourceCol = col - displacement;
        return isShiftableTile(row, sourceCol) ? board[row].charAt(sourceCol) : 'W';
    }

    public boolean canShift(int row, int amount) {
        return boardShift.canShift(BoardShift.sliderForRow(row), amount);
    }

    public boolean shiftSlider(int row, int amount) {
        return boardShift.shiftSlider(BoardShift.sliderForRow(row), amount);
    }

    // Send the unshifted rows; the receiver applies slider offsets separately.
    public String[] getBoardRows() {
        return board.clone();
    }

    public void setBoardState(String[] rows, int[] offsets) {
        if (rows == null || rows.length != ROWS) {
            throw new IllegalArgumentException("Board must have " + ROWS + " rows");
        }

        String[] newBoard = rows.clone();
        for (int row = 0; row < ROWS; row++) {
            if (newBoard[row] == null || newBoard[row].length() != COLS) {
                throw new IllegalArgumentException(
                        "Board row " + row + " must have " + COLS + " columns");
            }

            for (int col = 0; col < COLS; col++) {
                char tile = newBoard[row].charAt(col);
                if (tile != 'S' && tile != 'W') {
                    throw new IllegalArgumentException(
                            "Invalid tile at row " + row + ", column " + col);
                }
            }
        }

        // setOffsets validates every offset before changing any slider.
        boardShift.setOffsets(offsets);
        board = newBoard;
    }

    public int[] getShiftOffsets() {
        int[] offsets = boardShift.getOffsets();
        return offsets;
    }

    public boolean canEnter(Piece mover, int player, Piece[] playerPieces, int row, int col) {
        if (!isPlayable(row, col)) {
            return false;
        }

        // players pieces occupy their own squares
        for (Piece p : playerPieces) {
            if (p != mover && p.getRow() == row && p.getCol() == col) {
                return false;
            }
        }
        Door destinationDoor = doorAt(row, col);

        if (destinationDoor != null) {
            Door home = homeFor(player);

            boolean leavingHome =
                    destinationDoor == home
                    && home.covers(mover.getRow(), mover.getCol());

            boolean reachingGoal =
                    destinationDoor == Piece.goalFor(player)
                    && destinationDoor.isEntrance(row, col);

            // with the new pieces, canEnter makes sure the pieces are able to be moved outside of home without being locked in
            // this may need to be updated in the future ?
            return leavingHome || reachingGoal;
        }
        return tileAt(row, col) == 'S';
    }

    public boolean hasLegalMove(Piece piece, int player, Piece[] playerPieces) {
        int row = piece.getRow();
        int col = piece.getCol();

        return canEnter(piece, player, playerPieces, row - 1, col)
                || canEnter(piece, player, playerPieces, row + 1, col)
                || canEnter(piece, player, playerPieces, row, col - 1)
                || canEnter(piece, player, playerPieces, row, col + 1);
        }
}
