package game;

import java.util.Objects;

public record GameSettings(
        Modes mode,
        int playerCount,
        int piecesPerPlayer,
        Connection connection,
        int turnSeconds,
        boolean randomizeBoard) {

    public enum Connection { LOCAL, ONLINE, BOT }

    public GameSettings {
        Objects.requireNonNull(mode, "Mode is required");
        Objects.requireNonNull(connection, "Connection is required");
        if (playerCount < 2 || playerCount > 4) {
            throw new IllegalArgumentException("Choose two to four players");
        }
        if (piecesPerPlayer < 1 || piecesPerPlayer > 4) {
            throw new IllegalArgumentException("Choose one to four pieces per player");
        }
        if (turnSeconds < 0) {
            throw new IllegalArgumentException("Turn duration cannot be negative");
        }
        if (connection != Connection.LOCAL && playerCount != 2) {
            throw new IllegalArgumentException("Online and Bot matches use two players");
        }
        if (mode == Modes.Timed && connection != Connection.BOT) {
            throw new IllegalArgumentException("Timed matches use a bot");
        }
    }

    public static GameSettings forMode(Modes mode, int players, boolean online, int seconds) {
        Connection connection = online ? Connection.ONLINE
                : mode.usesBot() ? Connection.BOT : Connection.LOCAL;
        return new GameSettings(mode, players, mode.getPiecesPerPlayer(),
                connection, seconds, true);
    }

    public boolean online() {
        return connection == Connection.ONLINE;
    }

    public boolean usesBot() {
        return connection == Connection.BOT;
    }
}
