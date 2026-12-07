import java.util.Locale;

public enum Modes {
    Clasic(4),
    OneVOne(1),
    Timed(1),
    Shuffle(4);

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
            case "classic" -> Clasic;
            case "1v1" -> OneVOne;
            case "timed" -> Timed;
            case "shuffle" -> Shuffle;
            default -> throw new IllegalArgumentException(
                    "Unknown mode: " + value
            );
        };
    }
}