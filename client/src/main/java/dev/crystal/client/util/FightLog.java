package dev.crystal.client.util;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.crystal.client.CrystalClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Your past fights, oldest first, kept in fights.json. Filled while the Kampfbericht module is on. */
public final class FightLog {

    public static final int LOST = -1, OPEN = 0, WON = 1;
    private static final int MOST = 500;

    public record Fight(String opponent, int result, int hits, int swings, int combo, int taken, long ms, long at) {
        public int accuracy() { return swings == 0 ? 0 : Math.round(100f * Math.min(hits, swings) / swings); }
        public String time() { return String.format(java.util.Locale.ROOT, "%d:%02d", ms / 60000, ms / 1000 % 60); }
    }

    private static final Gson GSON = new Gson();
    private static List<Fight> fights;
    private static boolean broken;
    /** One write after the other, off the game's thread. */
    private static CompletableFuture<Void> writing = CompletableFuture.completedFuture(null);

    private FightLog() {}

    private static Path file() { return CrystalPaths.inGame().resolve("fights.json"); }

    public static List<Fight> all() {
        if (fights == null) {
            fights = new ArrayList<>();
            try {
                if (Files.exists(file())) {
                    List<Fight> read = GSON.fromJson(Files.readString(file()), new TypeToken<ArrayList<Fight>>() {}.getType());
                    if (read != null) for (Fight f : read) if (f != null && f.opponent() != null) fights.add(f);
                }
            } catch (Exception e) {
                // Left as it is: writing now would throw the old fights away.
                broken = true;
                CrystalClient.LOGGER.warn("[Blossom] fights.json could not be read", e);
            }
        }
        return fights;
    }

    public static Fight add(CombatTracker.Round round, int result) {
        Fight fight = new Fight(round.opponent(), result, round.hits(), round.swings(), round.longestCombo(), round.hitsTaken(), round.durationMs(), System.currentTimeMillis());
        all().add(fight);
        while (fights.size() > MOST) fights.remove(0);
        save();
        return fight;
    }

    public static void clear() {
        all().clear();
        broken = false;
        save();
    }

    /** {won, lost} against this player. */
    public static int[] record(String opponent) {
        int[] r = new int[2];
        for (Fight f : all()) if (f.opponent().equals(opponent) && f.result() != OPEN) r[f.result() == WON ? 0 : 1]++;
        return r;
    }

    private static void save() {
        if (broken) return;
        String text = GSON.toJson(fights);
        Path to = file();
        writing = writing.thenRunAsync(() -> {
            try {
                Files.createDirectories(to.getParent());
                Files.writeString(to, text);
            } catch (Exception e) {
                CrystalClient.LOGGER.warn("[Blossom] fights.json could not be written", e);
            }
        });
    }
}
