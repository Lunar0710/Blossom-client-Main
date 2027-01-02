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

/** Whole skies in place of the game's: northern lights, a galaxy, dusk, towering clouds, a giant moon, a ringed planet, a black hole. Painted by {@link dev.crystal.client.render.WorldEffect}. */
public class SkyStyle extends Module {

    /** Number in world.fsh and its two colours. */
    /** Its number in the shader, its two colours and the colour it has just above the ground. */
    private record Look(int number, int first, int second, int horizon) {}

    public static final int MIRROR = 6;

    private static final String FIRST = "Polarlicht";
    private static final Map<String, Look> LOOKS = new LinkedHashMap<>();
    static {
        LOOKS.put(FIRST, new Look(1, 0xFF1AFF73, 0xFF3380FF, 0xFF070822));
        LOOKS.put("Rosa Polarlicht", new Look(1, 0xFFFF408C, 0xFF9933FF, 0xFF15070F));
        LOOKS.put("Galaxie", new Look(2, 0xFF6B1FBF, 0xFFFF59BF, 0xFF290E58));
        LOOKS.put("Abendrot", new Look(3, 0xFF5C33BF, 0xFFFF808C, 0xFFFF7A87));
        LOOKS.put("Kino-Wolken", new Look(4, 0xFF1F57D9, 0xFFBFE0FF, 0xFFB6DFFC));
        LOOKS.put("Glashimmel", new Look(5, 0xFF731ACC, 0xFFE666FF, 0xFF3A7BE0));
        LOOKS.put("Spiegelwelt", new Look(MIRROR, 0xFF4D8FFA, 0xFF9ECCFF, 0xFF9ECCFF));
        LOOKS.put("Gewitter", new Look(7, 0xFF1C212E, 0xFF5C6375, 0xFF4A5063));
        LOOKS.put("Pinke Wolken", new Look(8, 0xFF5B3FC4, 0xFFFF8FC8, 0xFFFFC2DC));
        LOOKS.put("Blaue Wolken", new Look(8, 0xFF1E63E0, 0xFFA9DBFF, 0xFFCCECF7));
        LOOKS.put("Goldene Stunde", new Look(8, 0xFF7A4BB8, 0xFFFFA45C, 0xFFFFC78C));
        LOOKS.put("Riesenmond", new Look(9, 0xFF1B3C8F, 0xFFA8CCFF, 0xFF15273F));
        LOOKS.put("Blutmond", new Look(9, 0xFF7A0F1E, 0xFFFF5A4A, 0xFF41090B));
        LOOKS.put("Ringplanet", new Look(10, 0xFF4A2BB8, 0xFFFFA36B, 0xFF4A3A78));
        LOOKS.put("Bergpanorama", new Look(11, 0xFF3A2A86, 0xFFFF8E7A, 0xFF2B2227));
        LOOKS.put("Sternschnuppen", new Look(12, 0xFF3B1E9E, 0xFFC58BFF, 0xFF855AE6));
        LOOKS.put("Schwarzes Loch", new Look(13, 0xFF5B2BD0, 0xFFFF8A3C, 0xFF140F30));
        LOOKS.put("Sonnenfinsternis", new Look(14, 0xFF3A1C8C, 0xFFFF9A52, 0xFF0F080E));
        LOOKS.put("Retro-Sonne", new Look(15, 0xFF4A1690, 0xFFFF4FA8, 0xFF2A0A4A));
        LOOKS.put("Spiralgalaxie", new Look(16, 0xFF4F6BFF, 0xFFFF7FD0, 0xFF0B0F3A));
        LOOKS.put("Erdaufgang", new Look(17, 0xFF1D5FD6, 0xFF7FC4FF, 0xFF020305));
        LOOKS.put("Lila Wirbel", new Look(18, 0xFF4A1FC4, 0xFFFF6FD8, 0xFF4E1A80));
        LOOKS.put("Regenbogen", new Look(19, 0xFF2F7BEA, 0xFFBFE4FF, 0xFFDAF2F7));
        LOOKS.put("Kirschblütenhimmel", new Look(20, 0xFF5A4FC0, 0xFFFFA6CE, 0xFFFFCCE6));
    }

    private String look = FIRST;
    private boolean ownColors = false, hideClouds = true, haze = true, quick = false;
    private int first = 0xFFFF4FAB, second = 0xFF7A3CFF;
    private float speed = 100f, tint = 50f, flashes = 60f, mirrorHeight = 90f;

    public SkyStyle() {
        super("Himmel", "Ganze Himmel zum Aussuchen: Polarlicht, Galaxien, Kirschblüten, Regenbogen, Sonnenfinsternis, Retro-Sonne, Erdaufgang, Schwarzes Loch, Gewitter oder deine Welt kopfüber", ModuleCategory.RENDER);
    }

    public int number() { return LOOKS.get(look).number(); }
    public int first() { return ownColors ? first : LOOKS.get(look).first(); }
    public int second() { return ownColors ? second : LOOKS.get(look).second(); }
    /** The colour just above the ground; with own colours the second one, as bright as the sky has it there. */
    public int horizon() {
        int own = LOOKS.get(look).horizon();
        if (!ownColors) return own;
        float scale = Math.min(1f, light(own) / Math.max(1f, light(second)));
        return 0xFF000000 | Math.round((second >> 16 & 0xFF) * scale) << 16 | Math.round((second >> 8 & 0xFF) * scale) << 8 | Math.round((second & 0xFF) * scale);
    }
    private static float light(int rgb) { return 0.299f * (rgb >> 16 & 0xFF) + 0.587f * (rgb >> 8 & 0xFF) + 0.114f * (rgb & 0xFF); }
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
