package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.PingMeter;
import java.util.List;

public class PingDisplay extends HudModule {

    private float good = 80f, fair = 150f;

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
        return ping < 0 ? "Ping: N/A" : "Ping: " + ping + "ms";
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Grün bis (ms)", () -> good, v -> good = v, 20f, 200f, 10f, 0),
                new SliderSetting("Gelb bis (ms)", () -> fair, v -> fair = v, 40f, 400f, 10f, 0));
    }
}
