package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.util.CombatTracker;
import java.util.List;
import java.util.Locale;

/** Kills, deaths and the kill streak since the game was started. */
public class SessionStats extends HudModule {

    private boolean ratio = true, streak = true;

    public SessionStats() {
        super("SessionStats", "Deine Kills, Tode, K/D und Serie seit dem Spielstart", 345, 180);
    }

    @Override
    public String getText() {
        int kills = CombatTracker.kills(), deaths = CombatTracker.deaths();
        StringBuilder text = new StringBuilder("Kills: ").append(kills).append("  Tode: ").append(deaths);
        if (ratio) text.append("  K/D: ").append(String.format(Locale.ROOT, "%.2f", kills / (double) Math.max(1, deaths)));
        if (streak) text.append("  Serie: ").append(CombatTracker.streak());
        return text.toString();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("K/D zeigen", () -> ratio, v -> ratio = v, true),
                new BooleanSetting("Serie zeigen", () -> streak, v -> streak = v, true),
                new ButtonSetting("Zurücksetzen", () -> "Auf null stellen", CombatTracker::clearSession));
    }
}
