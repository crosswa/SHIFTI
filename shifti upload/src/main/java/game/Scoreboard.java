package game;

//Wins and captures for the current session (one board, across "Try Again" rounds).
//Every win and capture is also added to the all-time Leaderboard.
public class Scoreboard {

    private final String[] names;
    private final Leaderboard leaderboard;
    private final int[] wins;
    private final int[] captures;
    private final int[] roundCaptures; //only this round, used for online syncing

    public Scoreboard(String[] names, Leaderboard leaderboard) {
        this.names = names;
        this.leaderboard = leaderboard;
        wins = new int[names.length];
        captures = new int[names.length];
        roundCaptures = new int[names.length];
    }

    public void recordWin(int player) {
        wins[player - 1]++;
        leaderboard.addWin(names[player - 1]);
    }

    public void recordCapture(int player) {
        captures[player - 1]++;
        roundCaptures[player - 1]++;
        leaderboard.addCapture(names[player - 1]);
    }

    public void startNewRound() {
        for (int i = 0; i < roundCaptures.length; i++) {
            roundCaptures[i] = 0;
        }
    }

    //Online play: the other window reports this round's captures; record any we haven't seen.
    //A lower number means the other window started a new round.
    public void syncRoundCaptures(int[] reported) {
        for (int i = 0; i < roundCaptures.length; i++) {
            if (reported[i] < roundCaptures[i]) {
                roundCaptures[i] = reported[i];
            }
            while (roundCaptures[i] < reported[i]) {
                recordCapture(i + 1);
            }
        }
    }

    public String getName(int player) { return names[player - 1]; }
    public int getWins(int player) { return wins[player - 1]; }
    public int getCaptures(int player) { return captures[player - 1]; }
    public int getRoundCaptures(int player) { return roundCaptures[player - 1]; }

    //One line for the board (W = wins, C = captures, kept short so four players fit)
    public String summary() {
        String text = "";
        for (int i = 0; i < names.length; i++) {
            text += names[i] + "  W: " + wins[i] + "  C: " + captures[i] + "     ";
        }
        return text.trim();
    }
}
