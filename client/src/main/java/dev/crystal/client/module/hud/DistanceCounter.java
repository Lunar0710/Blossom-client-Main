package dev.crystal.client.module.hud;

import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Locale;

/** The way since the start of the game. */
public class DistanceCounter extends HudModule {

    private double way = 0, lastX, lastY, lastZ;
    private long lastAt = 0;

    public DistanceCounter() {
        super("Kilometerzähler", "Wie weit du seit dem Start gelaufen und geflogen bist", 150, 116);
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        long now = System.currentTimeMillis();
        double x = player.getX(), y = player.getY(), z = player.getZ();
        double step = Math.sqrt((x - lastX) * (x - lastX) + (y - lastY) * (y - lastY) + (z - lastZ) * (z - lastZ));
        // A long gap or a big jump is a teleport or another world, not a way.
        if (now - lastAt < 1000 && step < 20) way += step;
        lastX = x; lastY = y; lastZ = z; lastAt = now;
        return "Strecke: " + (way < 1000 ? Math.round(way) + " m" : String.format(Locale.ROOT, "%.2f km", way / 1000));
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ButtonSetting("Von vorne", () -> "Auf 0 setzen", () -> way = 0));
    }
}
