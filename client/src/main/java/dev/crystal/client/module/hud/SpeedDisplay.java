package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Setting;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Movement speed in blocks per second, measured from the player's position between refreshes. */
public class SpeedDisplay extends HudModule {

    private static final String BLOCKS = "Blöcke/s", KMH = "km/h";

    private boolean horizontalOnly = true, showPeak = false;
    private String unit = BLOCKS;
    private double peak = 0;
    private long peakAt = 0;

    private double lastX, lastY, lastZ;
    private long lastAt = 0;
    private double speed = 0;

    public SpeedDisplay() {
        super("SpeedDisplay", "Wie schnell du bist, in Blöcken pro Sekunde", 4, 176);
    }

    @Override
    public String getText() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "Speed: -";

        long now = System.currentTimeMillis();
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        if (lastAt != 0 && now > lastAt) {
            double dx = x - lastX, dz = z - lastZ, dy = horizontalOnly ? 0 : y - lastY;
            double measured = Math.sqrt(dx * dx + dy * dy + dz * dz) / ((now - lastAt) / 1000.0);
            // Light smoothing so the number doesn't flicker between refreshes.
            speed = speed * 0.4 + measured * 0.6;
        }
        lastX = x; lastY = y; lastZ = z; lastAt = now;
        // The fastest of the last ten seconds; a teleport is no speed.
        if (speed < 200 && (speed >= peak || now - peakAt > 10_000)) {
            peak = speed;
            peakAt = now;
        }
        return "Speed: " + show(speed) + (KMH.equals(unit) ? " km/h" : " b/s") + (showPeak ? "  Max: " + show(peak) : "");
    }

    private String show(double blocks) {
        return KMH.equals(unit) ? String.format("%.1f", blocks * 3.6) : String.format("%.2f", blocks);
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Horizontal Only", () -> horizontalOnly, v -> horizontalOnly = v, true),
                new EnumSetting("Einheit", () -> unit, v -> unit = v, List.of(BLOCKS, KMH)),
                new BooleanSetting("Höchstwert (10 s)", () -> showPeak, v -> showPeak = v, false));
    }
}
