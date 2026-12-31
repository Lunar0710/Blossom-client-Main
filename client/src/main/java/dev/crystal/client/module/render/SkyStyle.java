package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Whole skies in place of the game's: northern lights, a galaxy, dusk, long clouds, a sky of broken glass. Painted by {@link dev.crystal.client.render.WorldEffect}. */
public class SkyStyle extends Module {

    /** Number in world.fsh and its two colours. */
    private record Look(int number, int first, int second) {}

    public static final int MIRROR = 6;

    private static final String FIRST = "Polarlicht";
    private static final Map<String, Look> LOOKS = new LinkedHashMap<>();
    static {
        LOOKS.put(FIRST, new Look(1, 0xFF1AFF73, 0xFF3380FF));
        LOOKS.put("Rosa Polarlicht", new Look(1, 0xFFFF408C, 0xFF9933FF));
        LOOKS.put("Galaxie", new Look(2, 0xFF6B1FBF, 0xFFFF59BF));
        LOOKS.put("Abendrot", new Look(3, 0xFF5C33BF, 0xFFFF808C));
        LOOKS.put("Kino-Wolken", new Look(4, 0xFF1F57D9, 0xFFBFE0FF));
        LOOKS.put("Glashimmel", new Look(5, 0xFF731ACC, 0xFFE666FF));
        LOOKS.put("Spiegelwelt", new Look(MIRROR, 0xFF4D8FFA, 0xFF9ECCFF));
        LOOKS.put("Gewitter", new Look(7, 0xFF1C212E, 0xFF5C6375));
    }

    private String look = FIRST;
    private boolean ownColors = false, hideClouds = true, haze = true, quick = false;
    private int first = 0xFFFF4FAB, second = 0xFF7A3CFF;
    private float speed = 100f, tint = 50f, flashes = 60f, mirrorHeight = 90f;

    public SkyStyle() {
        super("Himmel", "Ganze Himmel zum Aussuchen: Polarlicht, Galaxie, Abendrot, Kino-Wolken, Gewitter, ein zerbrochener Glashimmel oder deine Welt kopfüber", ModuleCategory.RENDER);
    }

    public int number() { return LOOKS.get(look).number(); }
    public int first() { return ownColors ? first : LOOKS.get(look).first(); }
    public int second() { return ownColors ? second : LOOKS.get(look).second(); }
    public float speed() { return speed / 100f; }
    public float tint() { return tint / 100f; }
    public boolean hidesClouds() { return hideClouds; }
    public float flashes() { return flashes / 100f; }
    public float mirrorHeight() { return mirrorHeight; }
    public boolean isQuick() { return quick; }
    public boolean hasHaze() { return haze; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Himmel", () -> look, v -> look = LOOKS.containsKey(v) ? v : FIRST, List.copyOf(LOOKS.keySet())),
                new BooleanSetting("Eigene Farben", () -> ownColors, v -> ownColors = v, false),
                new ColorSetting("Farbe 1", () -> first, v -> first = v, 0xFFFF4FAB),
                new ColorSetting("Farbe 2", () -> second, v -> second = v, 0xFF7A3CFF),
                new SliderSetting("Tempo", () -> speed, v -> speed = v, 0f, 400f, 25f, 0),
                new SliderSetting("Blitze", () -> flashes, v -> flashes = v, 0f, 100f, 5f, 0),
                new SliderSetting("Höhe der Spiegelwelt", () -> mirrorHeight, v -> mirrorHeight = v, 40f, 200f, 10f, 0),
                new SliderSetting("Welt einfärben", () -> tint, v -> tint = v, 0f, 100f, 5f, 0),
                new BooleanSetting("Ferne verblasst in den Himmel", () -> haze, v -> haze = v, true),
                new BooleanSetting("Minecraft-Wolken ausblenden", () -> hideClouds, v -> hideClouds = v, true),
                new BooleanSetting("Schneller Modus", () -> quick, v -> quick = v, false));
    }
}
