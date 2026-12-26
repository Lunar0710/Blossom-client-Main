package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CombatTracker;
import java.util.List;

/** Hits in a row on another player that the server confirmed (see {@link CombatTracker}); being hit or missing ends it. */
public class ComboCounter extends HudModule {

    private float resetSeconds = 3f;

    public ComboCounter() {
        super("ComboCounter", "Zählt deine Treffer in Folge, die der Server bestätigt hat", 4, 172);
    }

    @Override
    public String getText() {
        boolean fresh = System.currentTimeMillis() - CombatTracker.lastHitAt() <= resetSeconds * 1000;
        int combo = fresh ? CombatTracker.combo() : 0;
        return combo <= 0 ? "Combo: -" : "Combo: " + combo;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new SliderSetting("Reset (s)", () -> resetSeconds, v -> resetSeconds = v, 1f, 10f, 0.5f));
    }
}
