package game;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

//Saves wins and captures to a file so they are still there next time the game opens.
public class Leaderboard {

    private final File file;
    private final Properties scores = new Properties();

    public Leaderboard(File file) {
        this.file = file;
        if (file.exists()) {
            try (FileInputStream in = new FileInputStream(file)) {
                scores.load(in);
            } catch (IOException e) {
                System.err.println("Could not read leaderboard: " + e.getMessage());
            }
        }
    }

    //Tests set "shifti.leaderboard" so they don't change the real scores.
    public static Leaderboard load() {
        String path = System.getProperty("shifti.leaderboard");
        if (path == null) {
            path = System.getProperty("user.home") + "/.minotaurs-maze/leaderboard.properties";
        }
        return new Leaderboard(new File(path));
    }

    public void addWin(String name) {
        scores.setProperty(name + ".wins", String.valueOf(getWins(name) + 1));
        save();
    }

    public void addCapture(String name) {
        scores.setProperty(name + ".captures", String.valueOf(getCaptures(name) + 1));
        save();
    }

    public int getWins(String name) {
        return Integer.parseInt(scores.getProperty(name + ".wins", "0"));
    }

    public int getCaptures(String name) {
        return Integer.parseInt(scores.getProperty(name + ".captures", "0"));
    }

    //Player names, most wins first (captures break ties).
    public List<String> getNames() {
        List<String> names = new ArrayList<>();
        for (String key : scores.stringPropertyNames()) {
            String name = key.substring(0, key.lastIndexOf('.'));
            if (!names.contains(name)) {
                names.add(name);
            }
        }
        names.sort((a, b) -> {
            if (getWins(a) != getWins(b)) {
                return getWins(b) - getWins(a);
            }
            return getCaptures(b) - getCaptures(a);
        });
        return names;
    }

    public void reset() {
        scores.clear();
        save();
    }

    private void save() {
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file)) {
            scores.store(out, "Minotaur's Maze leaderboard");
        } catch (IOException e) {
            System.err.println("Could not save leaderboard: " + e.getMessage());
        }
    }
}
