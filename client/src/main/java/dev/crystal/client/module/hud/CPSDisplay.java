package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.util.ClickCounter;

import java.util.List;

/**
 * Clicks per second, left and right. It used to count through a method
 * nothing ever called, so it always said 0; the clicks now come from
 * ClickCounter, which sees every press.
 */
public class CPSDisplay extends HudModule {

    private boolean showRight = true, showPeak = false;
    private int peak = 0;
    private long peakAt = 0;

    public CPSDisplay() {
        super("CPS", "Klicks pro Sekunde, links und rechts", 4, 28);
    }

    @Override
    public String getText() {
        // HUD text is built on the render thread, where the counter can hook in.
        ClickCounter.install();
        int left = ClickCounter.cps(true);
        long now = System.currentTimeMillis();
        if (left >= peak || now - peakAt > 10_000) {
            peak = left;
            peakAt = now;
        }
        return "CPS: " + left + (showRight ? " | " + ClickCounter.cps(false) : "") + (showPeak ? "  Max: " + peak : "");
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Rechtsklick zeigen", () -> showRight, v -> showRight = v, true),
                new BooleanSetting("Höchstwert (10 s)", () -> showPeak, v -> showPeak = v, false));
    }
}
