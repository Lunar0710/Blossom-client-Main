package dev.crystal.client.module.render;

import com.google.gson.JsonObject;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Colour grading for the world. A look sets every slider at once; moving a
 * slider afterwards makes it your own.
 *
 * Runs as a post effect (assets/crystal/post_effect/color_grade.json) after
 * the world is drawn, so the HUD and menus keep their normal colours.
 * {@link dev.crystal.client.util.PostEffects} switches the effect on and off
 * (combined with MotionBlur when both are on); the values reach the shader
 * through MixinPostEffectPass, in the order of the constants below.
 */
public class ColorSaturation extends Module {

    /** Places in {@link #values()}; the uniform block in color_grade.fsh and both JSONs have the same order. */
    private static final int SATURATION = 0, HUE = 1, BRIGHTNESS = 2, CONTRAST = 3, VIBRANCE = 4, WARMTH = 5, TINT = 6,
            SHADOWS = 7, HIGHLIGHTS = 8, SPLIT = 9, FADE = 10, VIGNETTE = 11, STRENGTH = 12;

    private static final String OWN = "Eigene Werte", FIRST = "Lebendig";
    private static final float[] NEUTRAL = {1f, 0f, 1f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f};

    private static final Map<String, float[]> LOOKS = new LinkedHashMap<>();
    static {
        //                              Sat  Hue  Bri    Con    Vib   Warm  Tint  Shad  High  Split Fade  Vign
        LOOKS.put(FIRST, new float[]{1.05f, 0f, 1f, 1.05f, 30f, 0f, 0f, 15f, -10f, 0f, 0f, 0f});
        LOOKS.put("Clean", new float[]{1f, 0f, 1f, 1.05f, 20f, 0f, 0f, 25f, -10f, 0f, 0f, 0f});
        LOOKS.put("Klare Sicht", new float[]{1.05f, 0f, 1.05f, 1f, 20f, 0f, 0f, 45f, -15f, 0f, 0f, 0f});
        LOOKS.put("Sakura", new float[]{1f, 0f, 1f, 1f, 25f, 5f, 35f, 20f, -10f, 0f, 0f, 0f});
        LOOKS.put("Kino", new float[]{1f, 0f, 1f, 1.1f, 15f, 0f, 0f, 5f, 5f, 40f, 0f, 10f});
        LOOKS.put("Goldene Stunde", new float[]{1.05f, 0f, 1f, 1.05f, 20f, 40f, 5f, 15f, -5f, 0f, 0f, 0f});
        LOOKS.put("Eiskalt", new float[]{0.95f, 0f, 1f, 1.05f, 15f, -40f, 0f, 15f, -10f, 0f, 0f, 0f});
        LOOKS.put("Pastell", new float[]{0.85f, 0f, 1.05f, 0.95f, 20f, 0f, 10f, 30f, -5f, 0f, 10f, 0f});
        LOOKS.put("Neon", new float[]{1.25f, 0f, 1f, 1.1f, 45f, -5f, 10f, 10f, -10f, 0f, 0f, 0f});
        LOOKS.put("Retro", new float[]{0.85f, 0f, 1f, 1f, 0f, 25f, -5f, 5f, 0f, 15f, 25f, 10f});
        LOOKS.put("Düster", new float[]{0.7f, 0f, 0.9f, 1.15f, 0f, -15f, 0f, -10f, 0f, 10f, 0f, 25f});
        LOOKS.put("Schwarzweiß", new float[]{0f, 0f, 1f, 1.15f, 0f, 0f, 0f, 10f, 5f, 0f, 0f, 0f});
        LOOKS.put(OWN, null);
    }

    private String look = FIRST;
    private final float[] v = LOOKS.get(FIRST).clone();
    private float strength = 100f;

    public ColorSaturation() {
        super("ColorSaturation", "Fertige Farblooks für die Welt oder jeder Regler nach deinem Geschmack", ModuleCategory.RENDER);
    }

    /** What the shader gets: the values as they are in its uniform block, percentages as 0 to 1. */
    public float[] values() {
        float[] out = java.util.Arrays.copyOf(v, 16); // three spare ones: a uniform block is counted in fours
        for (int i = VIBRANCE; i <= VIGNETTE; i++) out[i] /= 100f;
        out[STRENGTH] = strength / 100f;
        return out;
    }

    /** The shader's maths for one colour, for the menu's preview; {@code edge} is 0 in the middle and 1 in the corners. */
    public static int grade(int argb, float[] u, float edge) {
        float r0 = (argb >> 16 & 0xFF) / 255f, g0 = (argb >> 8 & 0xFF) / 255f, b0 = (argb & 0xFF) / 255f;
        double angle = Math.toRadians(u[HUE]);
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle), k = 0.57735026f, dot = k * (r0 + g0 + b0) * k * (1 - c);
        float r = r0 * c + k * (b0 - g0) * s + dot, g = g0 * c + k * (r0 - b0) * s + dot, b = b0 * c + k * (g0 - r0) * s + dot;
        r *= 1f + 0.20f * u[WARMTH] + 0.12f * u[TINT];
        g *= 1f + 0.03f * u[WARMTH] - 0.12f * u[TINT];
        b *= 1f - 0.20f * u[WARMTH] + 0.12f * u[TINT];
        float luma = luma(r, g, b), colourful = clamp(Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)));
        float sat = u[SATURATION] * (1f + u[VIBRANCE] * (1f - colourful));
        r = ((luma + (r - luma) * sat - 0.5f) * u[CONTRAST] + 0.5f) * u[BRIGHTNESS];
        g = ((luma + (g - luma) * sat - 0.5f) * u[CONTRAST] + 0.5f) * u[BRIGHTNESS];
        b = ((luma + (b - luma) * sat - 0.5f) * u[CONTRAST] + 0.5f) * u[BRIGHTNESS];
        float l = clamp(luma(r, g, b)), d = 1f - l;
        float light = (1f + 0.9f * u[SHADOWS] * d * d * d) * (1f + 0.4f * u[HIGHLIGHTS] * l * l), t = l * l * (3f - 2f * l);
        r = r * light + u[SPLIT] * (-0.06f + 0.16f * t);
        g = g * light + u[SPLIT] * 0.02f;
        b = b * light + u[SPLIT] * (0.07f - 0.15f * t);
        float e = clamp((edge - 0.45f) / 0.55f), dark = 1f - u[VIGNETTE] * e * e * (3f - 2f * e);
        r = clamp((r + (r * 0.8f + 0.12f - r) * u[FADE]) * dark);
        g = clamp((g + (g * 0.8f + 0.12f - g) * u[FADE]) * dark);
        b = clamp((b + (b * 0.8f + 0.12f - b) * u[FADE]) * dark);
        float mix = u[STRENGTH];
        return argb & 0xFF000000 | Math.round((r0 + (r - r0) * mix) * 255) << 16
                | Math.round((g0 + (g - g0) * mix) * 255) << 8 | Math.round((b0 + (b - b0) * mix) * 255);
    }

    private static float luma(float r, float g, float b) { return 0.299f * r + 0.587f * g + 0.114f * b; }

    private static float clamp(float x) { return Math.max(0f, Math.min(1f, x)); }

    private void choose(String name) {
        look = LOOKS.containsKey(name) ? name : FIRST;
        float[] values = LOOKS.get(look);
        if (values != null) System.arraycopy(values, 0, v, 0, v.length);
    }

    private void set(int i, float value) {
        v[i] = value;
        float[] values = LOOKS.get(look);
        if (values != null && Math.abs(values[i] - value) > 0.001f) look = OWN;
    }

    /**
     * Saved before there were looks, or taken over from another client: its
     * own values stay, and nothing else is added to them. All at their
     * neutral places means nothing was ever set, so that gets the first look.
     */
    @Override
    public void onSettingsLoaded(JsonObject saved) {
        if (saved.has("Look")) {
            // Untouched looks come as they are today: the sliders saved with them may be an older version's.
            String name = saved.get("Look").getAsString();
            if (LOOKS.get(name) != null) choose(name);
            return;
        }
        String[] names = {"Saturation", "Hue", "Brightness", "Contrast"};
        float[] kept = NEUTRAL.clone();
        for (int i = 0; i < names.length; i++) if (saved.has(names[i])) kept[i] = v[i];
        if (java.util.Arrays.equals(kept, NEUTRAL)) {
            choose(FIRST);
            return;
        }
        look = OWN;
        System.arraycopy(kept, 0, v, 0, v.length);
    }

    private SliderSetting slider(String name, int i, float min, float max, float step, int decimals) {
        return new SliderSetting(name, () -> v[i], x -> set(i, x), min, max, step, decimals);
    }

    @Override
    public List<Setting<?>> getSettings() {
        // The look comes first: loading it sets all values, and the saved ones after it only confirm them.
        return new ArrayList<>(List.of(
                new EnumSetting("Look", () -> look, this::choose, List.copyOf(LOOKS.keySet())),
                new SliderSetting("Stärke", () -> strength, x -> strength = x, 0f, 100f, 5f, 0),
                slider("Saturation", SATURATION, 0f, 2f, 0.05f, 2),
                slider("Leuchtkraft", VIBRANCE, -100f, 100f, 5f, 0),
                slider("Brightness", BRIGHTNESS, 0.5f, 1.5f, 0.05f, 2),
                slider("Contrast", CONTRAST, 0.5f, 1.5f, 0.05f, 2),
                slider("Schatten", SHADOWS, -100f, 100f, 5f, 0),
                slider("Lichter", HIGHLIGHTS, -100f, 100f, 5f, 0),
                slider("Wärme", WARMTH, -100f, 100f, 5f, 0),
                slider("Grün bis Pink", TINT, -100f, 100f, 5f, 0),
                slider("Hue", HUE, -180f, 180f, 5f, 0),
                slider("Kinofarben", SPLIT, 0f, 100f, 5f, 0),
                slider("Matt", FADE, 0f, 100f, 5f, 0),
                slider("Dunkle Ränder", VIGNETTE, 0f, 100f, 5f, 0)));
    }
}
