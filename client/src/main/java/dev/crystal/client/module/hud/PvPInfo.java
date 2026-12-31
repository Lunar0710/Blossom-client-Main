package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.util.CombatTracker;
import java.util.List;

/** The numbers of the fight going on, or of the last one: hits that counted, best combo, hits taken, accuracy. */
public class PvPInfo extends HudModule {

    private boolean accuracy = true;
    private boolean taken = true;

    public PvPInfo() {
        super("PvPInfo", "Treffer, beste Combo und Trefferquote im laufenden oder letzten Kampf", 4, 184);
    }

    @Override
    public String getText() {
        CombatTracker.Round round = CombatTracker.current();
        if (round == null) round = CombatTracker.lastRound();
        if (round == null) return "Hits: -";
        StringBuilder text = new StringBuilder("Hits: ").append(round.hits()).append("  Best: ").append(round.longestCombo());
        if (taken) text.append("  Taken: ").append(round.hitsTaken());
        if (accuracy) text.append("  Acc: ").append(round.accuracy()).append('%');
        return text.toString();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Trefferquote zeigen", () -> accuracy, v -> accuracy = v, true),
                new BooleanSetting("Kassierte Treffer zeigen", () -> taken, v -> taken = v, true));
    }
}
