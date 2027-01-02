package dev.crystal.client.module.render;

import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shadows, sunlight, mirroring water, glowing light and sun rays without a shader pack. Drawn by {@link dev.crystal.client.render.WorldEffect}. */
public class WorldShader extends Module {

    private static final String OWN = "Eigene Werte", FIRST = "Schön";
    private static final Map<String, float[]> PRESETS = new LinkedHashMap<>();
    static {
        PRESETS.put("Dezent", new float[]{50f, 20f, 20f, 45f, 40f, 45f, 20f, 35f});
        PRESETS.put(FIRST, new float[]{80f, 45f, 50f, 85f, 80f, 75f, 40f, 75f});
        PRESETS.put("Kino", new float[]{100f, 80f, 100f, 100f, 100f, 100f, 80f, 100f});
        PRESETS.put(OWN, null);
    }

    private static final String LOW = "Niedrig", MIDDLE = "Mittel", HIGH = "Hoch";
    private String quality = MIDDLE;
    private String preset = FIRST;
    private final float[] v = PRESETS.get(FIRST).clone();

    public WorldShader() {
        super("Blossom-Shader", "Schatten, warmes Sonnenlicht, spiegelndes Wasser, Leuchten und Strahlen, ohne Shaderpack. Kostet FPS", ModuleCategory.RENDER);
    }

    public boolean isQuick() { return LOW.equals(quality); }
    public boolean isMiddle() { return MIDDLE.equals(quality); }
    public float water() { return v[0] / 100f; }
    public float glow() { return v[1] / 100f; }
    public float rays() { return v[2] / 100f; }
    public float shadows() { return v[3] / 100f; }
    public float sunlight() { return v[4] / 100f; }
    public float corners() { return v[5] / 100f; }
    public float air() { return v[6] / 100f; }
    public float colors() { return v[7] / 100f; }

    private void choose(String name) {
        preset = PRESETS.containsKey(name) ? name : FIRST;
        float[] values = PRESETS.get(preset);
        if (values != null) System.arraycopy(values, 0, v, 0, v.length);
    }

    private void set(int i, float value) {
        v[i] = value;
        float[] values = PRESETS.get(preset);
        if (values != null && values[i] != value) preset = OWN;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Qualität", () -> quality, x -> quality = x, List.of(LOW, MIDDLE, HIGH)),
                new EnumSetting("Vorlage", () -> preset, this::choose, List.copyOf(PRESETS.keySet())),
                new SliderSetting("Schatten", () -> v[3], x -> set(3, x), 0f, 100f, 5f, 0),
                new SliderSetting("Sonnenlicht", () -> v[4], x -> set(4, x), 0f, 100f, 5f, 0),
                new SliderSetting("Dunkle Ecken", () -> v[5], x -> set(5, x), 0f, 100f, 5f, 0),
                new SliderSetting("Dunst", () -> v[6], x -> set(6, x), 0f, 100f, 5f, 0),
                new SliderSetting("Farben", () -> v[7], x -> set(7, x), 0f, 100f, 5f, 0),
                new SliderSetting("Wasser spiegelt", () -> v[0], x -> set(0, x), 0f, 100f, 5f, 0),
                new SliderSetting("Leuchten", () -> v[1], x -> set(1, x), 0f, 100f, 5f, 0),
                new SliderSetting("Sonnenstrahlen", () -> v[2], x -> set(2, x), 0f, 100f, 5f, 0));
    }
}
