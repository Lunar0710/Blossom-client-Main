package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CombatTracker;
import java.util.List;

/** Hits in a row on another player that the server confirmed (see {@link CombatTracker}); being hit or missing ends it. */
public class ComboCounter extends HudModule {

    private float resetSeconds = 3f;
    private boolean showBest = false, onlyActive = false, jump = true;
    private int best = 0;

    public ComboCounter() {
        super("ComboCounter", "Zählt deine Treffer in Folge, die der Server bestätigt hat", 4, 172);
    }

    @Override
    public String getText() {
        boolean fresh = System.currentTimeMillis() - CombatTracker.lastHitAt() <= resetSeconds * 1000;
        int combo = fresh ? CombatTracker.combo() : 0;
        best = Math.max(best, combo);
        if (combo <= 0 && onlyActive) return "";
        return "Combo: " + (combo <= 0 ? "-" : combo) + (showBest && best > 0 ? "  Rekord: " + best : "");
    }

    /** Each hit makes the number jump, the longer the combo the more. */
    @Override
    public float pop() {
        long since = System.currentTimeMillis() - CombatTracker.lastHitAt();
        if (!jump || since > 220 || CombatTracker.combo() <= 0) return 1f;
        float left = 1f - since / 220f;
        return 1f + (0.18f + Math.min(0.3f, CombatTracker.combo() * 0.03f)) * left * left;
    }

    /** White, then yellow from three hits, orange from five and red from eight. */
    @Override
    public Integer valueColor() {
        int combo = CombatTracker.combo();
        return combo >= 8 ? (Integer) 0xFFFF4D4D : combo >= 5 ? (Integer) 0xFFFF9A3C : combo >= 3 ? (Integer) 0xFFFFD84A : null;
    }

    @Override
    public boolean colouredWhenClean() { return true; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Reset (s)", () -> resetSeconds, v -> resetSeconds = v, 1f, 10f, 0.5f),
                new BooleanSetting("Nur bei einer Combo", () -> onlyActive, v -> onlyActive = v, false),
                new BooleanSetting("Springt bei Treffern", () -> jump, v -> jump = v, true),
                new BooleanSetting("Rekord zeigen", () -> showBest, v -> showBest = v, false),
                new ButtonSetting("Rekord", () -> "Auf 0 setzen", () -> best = 0));
    }
}
