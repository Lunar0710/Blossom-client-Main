package dev.crystal.client.module.misc;

import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/**
 * Overrides {@link dev.crystal.client.mixin.MixinClientWorld}'s time read, which
 * every rendering path (sky colour, celestial bodies, ambient light) reads
 * from — client-side-only, the server's actual time is unaffected. This also
 * means anything client-side that legitimately reads world time (rare — most
 * gameplay math runs server-side) briefly sees the overridden value too, which
 * is the trade-off of overriding it in exactly one place instead of every
 * rendering call site individually.
 */
public class TimeChanger extends Module {

    public static final String DAY = "Day";
    public static final String NIGHT = "Night";
    public static final String NOON = "Noon";
    public static final String SUNSET = "Sunset";
    public static final String SUNRISE = "Sunrise";
    public static final String MIDNIGHT = "Midnight";

    public static final String OWN = "Eigene Uhrzeit";
    public static final String REAL = "Echte Uhrzeit";
    public static final String LAPSE = "Zeitraffer";
    private String time = DAY;
    private float hour = 9f;
    private float lapse = 60f;

    public TimeChanger() {
        super("TimeChanger", "Eigene Tageszeit, nur für dich", ModuleCategory.MISC);
    }

    public long getOverrideTicks() {
        return switch (time) {
            case NIGHT, MIDNIGHT -> 18000L;
            // Tick 0 is six in the morning.
            case OWN -> Math.floorMod(Math.round((hour - 6f) * 1000f), 24000);
            case REAL -> Math.floorMod((java.time.LocalTime.now().toSecondOfDay() - 6 * 3600) * 1000 / 3600, 24000);
            // A whole day and night in as many seconds as set.
            case LAPSE -> (long) (System.currentTimeMillis() % (long) (lapse * 1000) / (lapse * 1000.0) * 24000);
            case NOON -> 6000L;
            case SUNSET -> 12500L;
            case SUNRISE -> 23500L;
            default -> 1000L;
        };
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(new EnumSetting("Time", () -> time, v -> time = v,
                List.of(DAY, NOON, SUNSET, NIGHT, MIDNIGHT, SUNRISE, OWN, REAL, LAPSE)),
                new SliderSetting("Uhrzeit", () -> hour, v -> hour = v, 0f, 23.5f, 0.5f, 1),
                new SliderSetting("Zeitraffer: Sekunden pro Tag", () -> lapse, v -> lapse = v, 10f, 600f, 10f, 0));
    }
}
