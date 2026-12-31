package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.PingMeter;
import java.util.List;

public class PingDisplay extends HudModule {

    private float good = 80f, fair = 150f;
    private boolean showAverage = false, showSwing = false;
    /** One value a second for the last 30: average, and lowest to highest. */
    private final int[] past = new int[30];
    private int count = 0, next = 0;
    private long takenAt = 0;

    public PingDisplay() {
        super("Ping", "Dein Ping zum Server", 4, 52);
    }

    /** Green up to 80 ms, yellow up to 150, red above unless set otherwise: where hits start to feel late. */
    @Override
    public Integer valueColor() {
        int ping = PingMeter.get();
        return ping < 0 ? null : ping <= good ? 0xFF3DBE7A : ping <= fair ? 0xFFE8C547 : 0xFFE5484D;
    }

    @Override
    public String getText() {
        int ping = PingMeter.get();
        if (ping < 0) {
            count = next = 0;
            return "Ping: N/A";
        }
        long now = System.currentTimeMillis();
        if (now - takenAt >= 1000) {
            takenAt = now;
            past[next] = ping;
            next = (next + 1) % past.length;
            count = Math.min(count + 1, past.length);
        }
        String text = "Ping: " + ping + "ms";
        if (count == 0 || !showAverage && !showSwing) return text;
        int sum = 0, low = Integer.MAX_VALUE, high = 0;
        for (int i = 0; i < count; i++) {
            sum += past[i];
            low = Math.min(low, past[i]);
            high = Math.max(high, past[i]);
        }
        if (showAverage) text += "  Schnitt: " + sum / count;
        return showSwing ? text + "  Schwankung: " + (high - low) : text;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Grün bis (ms)", () -> good, v -> good = v, 20f, 200f, 10f, 0),
                new SliderSetting("Gelb bis (ms)", () -> fair, v -> fair = v, 40f, 400f, 10f, 0),
                new BooleanSetting("Schnitt (30 s)", () -> showAverage, v -> showAverage = v, false),
                new BooleanSetting("Schwankung (30 s)", () -> showSwing, v -> showSwing = v, false));
    }
}
