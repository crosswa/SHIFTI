package game;
import java.util.Locale;

public enum Modes {
    Classic(4),
    OneVOne(1),
    Timed(1),
    Custom(4);

    private final int piecesPerPlayer;

    Modes(int piecesPerPlayer) {
        this.piecesPerPlayer = piecesPerPlayer;
    }

    public int getPiecesPerPlayer() {
        return piecesPerPlayer;
    }

    public boolean usesBot() {
        return this == Timed;
    }

    public static Modes fromArgument(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "classic" -> Classic;
            case "1v1" -> OneVOne;
            case "timed" -> Timed;
            case "custom" -> Custom;
            default -> throw new IllegalArgumentException(
                    "Unknown mode: " + value
            );
        };
    }
}