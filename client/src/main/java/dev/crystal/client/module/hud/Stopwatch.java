package dev.crystal.client.module.hud;

import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;

import java.util.List;

/** A stopwatch that starts when you switch the module on, with hours and, if you like, tenths. */
public class Stopwatch extends HudModule {

    private long startedAt = System.currentTimeMillis();
    private boolean tenths = false;
    /** When it was paused, 0 while it runs. */
    private long pausedAt = 0;

    public Stopwatch() {
        super("Stopwatch", "Stoppuhr, die beim Einschalten losläuft", 4, 136);
    }

    @Override
    public void onEnable() {
        startedAt = System.currentTimeMillis();
        pausedAt = 0;
    }

    private void pause() {
        long now = System.currentTimeMillis();
        if (pausedAt == 0) pausedAt = now;
        else {
            startedAt += now - pausedAt;
            pausedAt = 0;
        }
    }

    @Override
    public String getText() {
        long ms = (pausedAt == 0 ? System.currentTimeMillis() : pausedAt) - startedAt;
        long seconds = ms / 1000, minutes = seconds / 60, hours = minutes / 60;
        String time = hours > 0
                ? String.format("%d:%02d:%02d", hours, minutes % 60, seconds % 60)
                : String.format("%02d:%02d", minutes, seconds % 60);
        if (tenths) time += "." + (ms / 100) % 10;
        return "Stoppuhr: " + time;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ButtonSetting("Uhr", () -> pausedAt == 0 ? "Anhalten" : "Weiter", this::pause),
                new ButtonSetting("Von vorne", () -> "Auf 0 setzen", this::onEnable),
                new BooleanSetting("Zehntelsekunden", () -> tenths, v -> tenths = v, false));
    }
}
