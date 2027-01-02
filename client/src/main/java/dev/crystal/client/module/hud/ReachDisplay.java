package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CombatTracker;

import java.util.Locale;
import java.util.List;

/**
 * The reach of your last hit, measured the way the server does: from your
 * eyes to the nearest point of the target's hitbox. It used to show the
 * distance to whatever you were looking at, which says nothing about a hit.
 * A hit the server confirmed shows as is; a swing that wasn't (yet) confirmed
 * is marked with "~". Shows "–" once nothing happened for a few seconds.
 */
public class ReachDisplay extends HudModule {

    private float seconds = 3f, decimals = 2f;
    private boolean average = false;

    public ReachDisplay() {
        super("ReachDisplay", "Reichweite deines letzten Treffers, gemessen wie auf dem Server", 4, 148);
    }

    @Override
    public String getText() {
        boolean[] confirmed = new boolean[1];
        double reach = CombatTracker.recentReach(Math.round(seconds * 1000), confirmed);
        double mean = average ? CombatTracker.averageReach() : -1;
        String after = mean < 0 ? "" : "  Ø: " + number(mean);
        return "Reach: " + (reach < 0 ? "–" : (confirmed[0] ? "" : "~") + number(reach)) + after;
    }

    private String number(double reach) {
        return String.format(Locale.ROOT, "%." + Math.round(decimals) + "f", reach);
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Bleibt stehen (s)", () -> seconds, v -> seconds = v, 1f, 15f, 1f, 0),
                new dev.crystal.client.module.BooleanSetting("Schnitt der letzten 10 Treffer", () -> average, v -> average = v, false),
                new SliderSetting("Nachkommastellen", () -> decimals, v -> decimals = v, 1f, 3f, 1f, 0));
    }
}
