import game.BoardLayout;
import game.BotPlayer;
import game.GameSettings;
import game.GameSettings.Connection;
import game.Modes;
import game.Piece;
import game.TurnTimer;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Arrays;

public class Version3Test {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static boolean hasRoute(String[] rows, int player) {
        BoardLayout.Door home = BoardLayout.homeFor(player);
        BoardLayout.Door goal = Piece.goalFor(player);
        boolean[][] seen = new boolean[15][13];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{home.entranceRow(), home.entranceCol()});
        seen[home.entranceRow()][home.entranceCol()] = true;
        while (!queue.isEmpty()) {
            int[] cell = queue.removeFirst();
            for (int[] next : new int[][]{
                    {cell[0] - 1, cell[1]}, {cell[0] + 1, cell[1]},
                    {cell[0], cell[1] - 1}, {cell[0], cell[1] + 1}}) {
                int row = next[0];
                int col = next[1];
                if (goal.isEntrance(row, col)) return true;
                if (BoardLayout.isPlayable(row, col) && !seen[row][col]
                        && BoardLayout.doorAt(row, col) == null && rows[row].charAt(col) == 'S') {
                    seen[row][col] = true;
                    queue.addLast(next);
                }
            }
        }
        return false;
    }

    private static void settings() {
        int count = 0;
        for (Connection connection : Connection.values()) {
            for (int players = 2; players <= 4; players++) {
                if (connection != Connection.LOCAL && players != 2) continue;
                for (int pieces = 1; pieces <= 4; pieces++) {
                    for (int seconds : new int[]{0, 60}) {
                        for (boolean randomize : new boolean[]{false, true}) {
                            GameSettings value = new GameSettings(
                                    Modes.Custom, players, pieces, connection, seconds, randomize);
                            check(value.playerCount() == players && value.piecesPerPlayer() == pieces,
                                    "Player and piece settings");
                            check(value.online() == (connection == Connection.ONLINE), "Online selection");
                            check(value.usesBot() == (connection == Connection.BOT), "Bot selection");
                            count++;
                        }
                    }
                }
            }
        }
        for (Connection connection : new Connection[]{Connection.ONLINE, Connection.BOT}) {
            try {
                new GameSettings(Modes.Custom, 3, 4, connection, 0, true);
                throw new AssertionError("Unsupported connection count accepted");
            } catch (IllegalArgumentException expected) {}
        }
        System.out.println("PASS V3-01 Custom settings and connection limits (" + count + " combinations)");
    }

    private static void boards() {
        for (int players = 2; players <= 4; players++) {
            BoardLayout board = new BoardLayout();
            String[] fixed = board.createBoard(players, false);
            check(Arrays.equals(fixed, board.createBoard(players, false)), "Fixed opening repeats");
            for (int run = 0; run < 10; run++) {
                String[] rows = board.createBoard(players, true);
                for (int player = 1; player <= players; player++) {
                    check(hasRoute(rows, player), "Missing route for player " + player);
                }
            }
        }
        System.out.println("PASS V3-02 Fixed openings and active-player routes (30 generated boards)");
    }

    private static void snapshots() {
        BoardLayout source = new BoardLayout();
        source.createBoard(4);
        source.shiftSlider(4, 1);
        source.shiftSlider(9, -1);
        BoardLayout receiver = new BoardLayout();
        receiver.setBoardState(source.getBoardRows(), source.getShiftOffsets());
        for (int row = 0; row < 15; row++) {
            for (int col = 0; col < 13; col++) {
                check(source.tileAt(row, col) == receiver.tileAt(row, col), "Snapshot tile mismatch");
            }
        }

        String[] saved = receiver.getBoardRows();
        int[] offsets = receiver.getShiftOffsets();
        String[] broken = saved.clone();
        broken[5] = "X".repeat(13);
        try {
            receiver.setBoardState(broken, offsets);
            throw new AssertionError("Invalid row accepted");
        } catch (IllegalArgumentException expected) {}
        int[] badOffsets = offsets.clone();
        badOffsets[12] = 1;
        try {
            receiver.setBoardState(saved, badOffsets);
            throw new AssertionError("Invalid offset accepted");
        } catch (IllegalArgumentException expected) {}
        check(Arrays.equals(saved, receiver.getBoardRows())
                && Arrays.equals(offsets, receiver.getShiftOffsets()), "Rejected state changed the board");
        String[] exported = receiver.getBoardRows();
        exported[0] = "";
        check(receiver.getBoardRows()[0].length() == 13, "Getter exposed internal rows");
        System.out.println("PASS V3-03 Board snapshot round-trip and invalid-state rejection");
    }

    private static void bot() {
        BotPlayer bot = new BotPlayer();
        for (int run = 0; run < 10; run++) {
            BoardLayout board = new BoardLayout();
            board.createBoard(2);
            Piece piece = new Piece(2, 11);
            for (int step = 0; step < 195 && !piece.isWin(2); step++) {
                BotPlayer.Move move = bot.chooseMove(board, piece, 2, new Piece[]{piece});
                check(move != null, "Bot failed to find an opening route");
                int row = piece.getRow() + move.rowChange();
                int col = piece.getCol() + move.colChange();
                check(board.canEnter(piece, 2, new Piece[]{piece}, row, col), "Bot chose an illegal move");
                piece.moveTo(row, col);
            }
            check(piece.isWin(2), "Bot failed to reach the goal");
        }
        check(bot.chooseShift((row, amount) -> false) == null, "Bot chose a blocked shift");
        BotPlayer.Shift shift = bot.chooseShift((row, amount) -> row == 6 && amount == -1);
        check(shift.row() == 6 && shift.amount() == -1, "Bot ignored allowed shifts");
        System.out.println("PASS V3-04 Bot routes (10 boards) and legal shift selection");
    }

    private static void timer() throws Exception {
        TurnTimer timer = new TurnTimer();
        Field deadline = TurnTimer.class.getDeclaredField("deadline");
        deadline.setAccessible(true);
        for (int seconds : new int[]{60, 30}) {
            deadline.setLong(timer, System.nanoTime() + seconds * 1_000_000_000L);
            check(timer.getSecondsRemaining() == seconds, "Incorrect countdown duration");
        }
        deadline.setLong(timer, System.nanoTime() + 100_000_000L);
        check(timer.getSecondsRemaining() == 1, "Final partial second must round up");
        deadline.setLong(timer, System.nanoTime() - 1_000_000L);
        check(timer.getSecondsRemaining() == 0, "Expired deadline must return zero");
        timer.stop();
        check(timer.getSecondsRemaining() == 0, "Stop must clear the deadline");
        System.out.println("PASS V3-05 Timer deadline calculations and stop (animation not exercised)");
    }

    public static void main(String[] args) throws Exception {
        settings();
        boards();
        snapshots();
        bot();
        timer();
        System.out.println("5/5 Version 3 model test groups passed.");
    }
}
