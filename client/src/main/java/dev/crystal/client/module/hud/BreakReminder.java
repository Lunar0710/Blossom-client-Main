package dev.crystal.client.module.hud;

import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;

import java.util.List;

/** A line for one minute after every so many minutes of playing. */
public class BreakReminder extends HudModule {

    private float every = 60f;
    private long since = System.currentTimeMillis();

    public BreakReminder() {
        super("Pausen-Erinnerung", "Sagt dir nach einer Weile, dass du mal Pause machen sollst", 150, 148);
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        long minutes = (System.currentTimeMillis() - since) / 60_000;
        // A minute long, each time the interval is full.
        return minutes == 0 || minutes % Math.round(every) != 0 ? "" : "Pause: Du spielst schon " + (minutes < 60 ? minutes + " min" : minutes / 60 + " h " + minutes % 60 + " min");
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Alle (Minuten)", () -> every, v -> every = v, 15f, 180f, 15f, 0),
                new ButtonSetting("Pause gemacht", () -> "Neu zählen", () -> since = System.currentTimeMillis()));
    }
}
