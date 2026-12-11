package game;

import controllers.BoardController;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;

public class BotPlayer {

    private BoardController activeBoard;
    private PauseTransition pause;

    public void activate(BoardController controller) {
        stop();
        activeBoard = controller;
    }

    public void stop() {
        if (pause != null) {
            pause.stop();
            pause = null;
        }
        activeBoard = null;
    }

    public void schedule(
            BoardController controller,
            BooleanSupplier hasRolled,
            Runnable rollDice) {

        if (activeBoard != controller) {
            return;
        }
        if (pause != null) {
            pause.stop();
        }
        if (controller.isGameOver() || !controller.isBotTurn()) {
            return;
        }

        pause = new PauseTransition(Duration.millis(350));
        pause.setOnFinished(event -> {
            if (activeBoard != controller
                    || controller.isGameOver()
                    || !controller.isBotTurn()) {
                return;
            }
            if (!hasRolled.getAsBoolean()) {
                rollDice.run();
            } else {
                controller.playBotAction();
            }
        });
        pause.play();
    }


    public record Move(int rowChange, int colChange) {}
    public record Shift(int row, int amount) {}
    private record Cell(int row, int col) {}

    private static final int[][] DIRECTIONS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1}
    };

    // Return one step along a shortest route on the current shifted board.
    public Move chooseMove(BoardLayout board, Piece piece, int player, Piece[] teammates) {
        Cell start = new Cell(piece.getRow(), piece.getCol());
        BoardLayout.Door goal = Piece.goalFor(player);
        if (goal.isEntrance(start.row(), start.col())) {
            return null;
        }

        Cell[][] previous = new Cell[BoardLayout.ROWS][BoardLayout.COLS];
        previous[start.row()][start.col()] = start;
        ArrayDeque<Cell> pending = new ArrayDeque<>();
        pending.add(start);

        while (!pending.isEmpty()) {
            Cell current = pending.removeFirst();
            // Door exit rules depend on the square the search is moving from.
            Piece probe = new Piece(current.row(), current.col());
            for (int[] direction : DIRECTIONS) {
                int row = current.row() + direction[0];
                int col = current.col() + direction[1];
                if (!BoardLayout.isPlayable(row, col)
                        || previous[row][col] != null
                        || !board.canEnter(probe, player, teammates, row, col)) {
                    continue;
                }

                Cell next = new Cell(row, col);
                previous[row][col] = current;
                if (goal.isEntrance(row, col)) {
                    while (!previous[next.row()][next.col()].equals(start)) {
                        next = previous[next.row()][next.col()];
                    }
                    return new Move(next.row() - start.row(), next.col() - start.col());
                }
                pending.addLast(next);
            }
        }

        // A shift may have broken the goal route. Spend moves on available neighbors.
        List<Move> available = new ArrayList<>();
        for (int[] direction : DIRECTIONS) {
            if (board.canEnter(piece, player, teammates,
                    start.row() + direction[0], start.col() + direction[1])) {
                available.add(new Move(direction[0], direction[1]));
            }
        }
        return available.isEmpty() ? null
                : available.get(ThreadLocalRandom.current().nextInt(available.size()));
    }

    public Shift chooseShift(BiPredicate<Integer, Integer> canShift) {
        List<Shift> available = new ArrayList<>();
        for (int row = BoardLayout.FIRST_PLAYABLE_ROW; row <= BoardLayout.LAST_PLAYABLE_ROW; row++) {
            for (int amount : new int[]{-1, 1}) {
                if (canShift.test(row, amount)) {
                    available.add(new Shift(row, amount));
                }
            }
        }
        return available.isEmpty() ? null
                : available.get(ThreadLocalRandom.current().nextInt(available.size()));
    }
}
