package dev.crystal.client.module.render;

import com.google.gson.JsonObject;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fog in two colours: one at the horizon, which the land fades into, and one
 * for the sky above, so the view runs from one into the other. A look brings
 * both; they can also drift or run through the rainbow. Night, rain and caves
 * keep their darkness.
 *
 * Colours and distances are for the open air only; the fog of water, lava and
 * powder snow can be switched off, that of blindness and darkness never. Hooked in MixinFogRenderer (colour, off), MixinAtmosphericFogModifier
 * (distances) and MixinSkyColor (the sky above).
 */
public class FogCustomizer extends Module {

    private static final String OWN = "Eigene Farben";
    private static final String STILL = "Ruhig", DRIFT = "Fließend", RAINBOW = "Regenbogen";
    private static final int DEFAULT_COLOR = 0xFFC0D8FF;

    /** Horizon and sky of each look. */
    private static final Map<String, int[]> LOOKS = new LinkedHashMap<>();
    static {
        LOOKS.put("Sakura", new int[]{0xFFFFB8D9, 0xFF9A78E0});
        LOOKS.put("Abendrot", new int[]{0xFFFFA468, 0xFF7450B4});
        LOOKS.put("Ozean", new int[]{0xFF9CEBE4, 0xFF2F74DA});
        LOOKS.put("Nordlicht", new int[]{0xFF84F2BE, 0xFF5B45C8});
        LOOKS.put("Lavendel", new int[]{0xFFE0CCFF, 0xFF7C84EC});
        LOOKS.put("Wüste", new int[]{0xFFF6D7A4, 0xFFD88858});
        LOOKS.put("Mitternacht", new int[]{0xFF5468B4, 0xFF141E50});
        LOOKS.put(OWN, null);
    }

    /** Brightness of the game's fog at noon (0xC0D8FF), what night and rain are measured against. */
    private static final float DAY_FOG = luma(0xFFC0D8FF), DAY_SKY = luma(0xFF78A7FF);

    private boolean disableFog = false, clearWater = false, clearLava = false, clearSnow = false;
    private float distanceMultiplier = 1f;
    private float density = 0f;
    private boolean customColor = true;
    private String look = "Sakura";
    private int color = DEFAULT_COLOR, skyColor = 0xFF8C7BFF;
    private boolean tintSky = true;
    private float strength = 100f;
    private String motion = STILL;
    private float speed = 1f;
    private boolean daylight = true;

    public FogCustomizer() {
        super("FogCustomizer", "Nebel und Himmel mit Farbverlauf, dichter, weiter weg oder ganz aus, auch in Wasser und Lava", ModuleCategory.RENDER);
    }

    public boolean isDisableFog() { return disableFog; }
    public boolean isCustomColor() { return customColor; }
    public boolean isTintSky() { return customColor && tintSky; }

    /** Whether the player sees open air: under water, in lava or blinded, the colours stay the game's own. */
    public static boolean inOpenAir() { return surroundings() == FogType.NONE; }

    /** Whether there is no fog at all where the camera is now. */
    public boolean noFog() {
        FogType in = surroundings();
        return in != null && switch (in) {
            case NONE -> disableFog;
            case WATER -> clearWater;
            case LAVA -> clearLava;
            case POWDER_SNOW -> clearSnow;
            default -> false;
        };
    }

    /** What the camera is in, or null while blindness or darkness decides what is seen. */
    private static FogType surroundings() {
        Minecraft mc = Minecraft.getInstance();
        // The fog is asked for once while the game is still starting, before there is a camera.
        if (mc.player == null) return null;
        //? if >=26 {
        /*var camera = mc.gameRenderer.mainCamera();
        *///?} else {
        var camera = mc.gameRenderer.getMainCamera();
        //?}
        return mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.DARKNESS) ? null : camera.getFluidInCamera();
    }

    /** The colour at the horizon right now, before day and night. */
    public int getColor() { return now(false); }

    /** The colour of the sky above right now, before day and night. */
    public int getSkyColor() { return now(true); }

    private int now(boolean sky) {
        double t = System.currentTimeMillis() % 3_600_000L / 1000.0 * speed;
        if (RAINBOW.equals(motion)) return 0xFF000000 | ColorUtil.hsbToRgb((float) (t / 40.0 % 1.0) + (sky ? 0.16f : 0f), sky ? 0.55f : 0.38f, 1f);
        int[] pair = LOOKS.get(look);
        int low = pair == null ? color : pair[0], high = pair == null ? skyColor : pair[1];
        if (DRIFT.equals(motion)) {
            // The two lean towards each other and back; never so far that the sky turns flat.
            float lean = 0.4f * (0.5f - 0.5f * (float) Math.cos(t * Math.PI * 2 / 24.0));
            return sky ? ColorUtil.mix(high, low, lean) : ColorUtil.mix(low, high, lean);
        }
        return sky ? high : low;
    }

    /** Colours the game's fog in place, as bright as the game has it at this moment. */
    public void tintFog(Vector4f fog) {
        if (!customColor || !inOpenAir()) return;
        int target = now(false);
        float scale = brightness((0.299f * fog.x + 0.587f * fog.y + 0.114f * fog.z) / DAY_FOG), mix = strength / 100f;
        fog.x += (Math.min(1f, (target >> 16 & 0xFF) / 255f * scale) - fog.x) * mix;
        fog.y += (Math.min(1f, (target >> 8 & 0xFF) / 255f * scale) - fog.y) * mix;
        fog.z += (Math.min(1f, (target & 0xFF) / 255f * scale) - fog.z) * mix;
    }

    /** The sky disc in the second colour; alpha stays. */
    public int tintSky(int vanilla) {
        int target = now(true), out = 0;
        float scale = brightness(luma(vanilla) / DAY_SKY);
        for (int shift = 16; shift >= 0; shift -= 8) {
            float v = vanilla >> shift & 0xFF, t = Math.min(255f, (target >> shift & 0xFF) * scale);
            out |= Math.round(v + (t - v) * strength / 100f) << shift;
        }
        return vanilla & 0xFF000000 | out;
    }

    /** Night and rain only exist in the overworld; the Nether's and the End's own fog is dark at all times. */
    private float brightness(float now) {
        Minecraft mc = Minecraft.getInstance();
        if (!daylight) return 1f;
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return 0.7f;
        return Math.max(0.04f, Math.min(1.1f, now));
    }

    /** Where the fog begins, from where the game has it. */
    public float start(float vanilla) {
        if (disableFog) return Float.MAX_VALUE / 4;
        float start = vanilla * distanceMultiplier;
        return density <= 0f ? start : Math.min(start, thickEnd() * 0.12f);
    }

    /** Where nothing is seen any more, from where the game has it. */
    public float end(float vanilla) {
        if (disableFog) return Float.MAX_VALUE / 2;
        float end = vanilla * distanceMultiplier;
        return density <= 0f ? end : Math.min(end, thickEnd());
    }

    /** From the edge of the view distance down to 20 blocks at full density. */
    private float thickEnd() {
        float clear = 1f - density / 100f;
        return 20f + Minecraft.getInstance().options.getEffectiveRenderDistance() * 16f * clear * clear;
    }

    private static float luma(int rgb) {
        return (0.299f * (rgb >> 16 & 0xFF) + 0.587f * (rgb >> 8 & 0xFF) + 0.114f * (rgb & 0xFF)) / 255f;
    }

    /** Set up before there were looks: the colour picked back then stays, and so does the game's sky. */
    @Override
    public void onSettingsLoaded(JsonObject saved) {
        if (saved.has("Farben") || !saved.has("Color") || color == DEFAULT_COLOR) return;
        look = OWN;
        tintSky = false;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Disable Fog", () -> disableFog, v -> disableFog = v, false),
                new BooleanSetting("Kein Nebel im Wasser", () -> clearWater, v -> clearWater = v, false),
                new BooleanSetting("Kein Nebel in Lava", () -> clearLava, v -> clearLava = v, false),
                new BooleanSetting("Kein Nebel im Pulverschnee", () -> clearSnow, v -> clearSnow = v, false),
                new BooleanSetting("Custom Color", () -> customColor, v -> customColor = v, true),
                new EnumSetting("Farben", () -> look, v -> look = LOOKS.containsKey(v) ? v : "Sakura", List.copyOf(LOOKS.keySet())),
                new ColorSetting("Color", () -> color, v -> color = v, DEFAULT_COLOR),
                new ColorSetting("Himmelsfarbe", () -> skyColor, v -> skyColor = v, 0xFF8C7BFF),
                new BooleanSetting("Himmel mitfärben", () -> tintSky, v -> tintSky = v, true),
                new SliderSetting("Farbstärke", () -> strength, v -> strength = v, 10f, 100f, 5f, 0),
                new EnumSetting("Bewegung", () -> motion, v -> motion = v, List.of(STILL, DRIFT, RAINBOW)),
                new SliderSetting("Tempo", () -> speed, v -> speed = v, 0.2f, 4f, 0.2f, 1),
                new BooleanSetting("Nachts dunkler", () -> daylight, v -> daylight = v, true),
                new SliderSetting("Dichte", () -> density, v -> density = v, 0f, 100f, 5f, 0),
                new SliderSetting("Distance", () -> distanceMultiplier, v -> distanceMultiplier = v, 1f, 10f, 0.5f, 1)
        );
    }
}
