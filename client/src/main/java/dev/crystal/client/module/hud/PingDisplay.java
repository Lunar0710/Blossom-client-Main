package dev.crystal.client.module.hud;

import dev.crystal.client.util.PingMeter;

public class PingDisplay extends HudModule {

    public PingDisplay() {
        super("Ping", "Dein Ping zum Server", 4, 52);
    }

    /** Green up to 80 ms, yellow up to 150, red above: where hits start to feel late. */
    @Override
    public Integer valueColor() {
        int ping = PingMeter.get();
        return ping < 0 ? null : ping <= 80 ? 0xFF3DBE7A : ping <= 150 ? 0xFFE8C547 : 0xFFE5484D;
    }

    @Override
    public String getText() {
        int ping = PingMeter.get();
        return ping < 0 ? "Ping: N/A" : "Ping: " + ping + "ms";
    }
}
