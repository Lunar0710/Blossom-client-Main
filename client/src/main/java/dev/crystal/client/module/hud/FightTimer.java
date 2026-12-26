package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CombatTracker;
import java.util.List;
import java.util.Locale;

/** How long you still count as fighting: many servers punish leaving the game during that time. */
public class FightTimer extends HudModule {

    private float seconds = 20f;
    private boolean hide = false;

    public FightTimer() {
        super("FightTimer", "Zählt herunter, wie lange du noch als „im Kampf“ giltst. Die Dauer stellst du wie auf deinem Server ein", 345, 156);
    }

    private float left() { return Math.max(0f, seconds - CombatTracker.sinceActionMs() / 1000f); }

    @Override
    public String getText() {
        float left = left();
        if (left <= 0f) return hide ? "" : "Kampf: frei";
        return "Kampf: " + (left < 5f ? String.format(Locale.ROOT, "%.1f s", left) : Math.round(left) + " s");
    }

    @Override
    public Integer valueColor() { return left() > 0f ? 0xFFFF5A54 : 0xFF6FE08A; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Dauer (s)", () -> seconds, v -> seconds = v, 5f, 60f, 1f, 0),
                new BooleanSetting("Ausblenden, wenn frei", () -> hide, v -> hide = v, false));
    }
}
