package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}; this holds the style and filters. */
public class Hitbox extends Module {

    private static final String MODE_STATIC = "Static";
    private static final String MODE_HEALTH = "Health";
    private static final String MODE_RAINBOW = "Rainbow";

    private static final String STYLE_BOX = "Rahmen", STYLE_CORNERS = "Ecken";

    private String style = STYLE_CORNERS;
    private int color = 0xFFf87171;
    private boolean gradient = true;
    private int second = 0xFFA78BFA;
    private float fill = 10f;
    private boolean markTarget = true;
    private int targetColor = 0xFFFF4FAB;
    private String colorMode = MODE_STATIC;
    private float alpha = 90f;
    private float lineWidth = 2f;
    private float range = 32f;
    private boolean playersOnly = false;
    private boolean showOwnHitbox = false;
    private float rainbowSpeed = 2f;

    public Hitbox() {
        super("Hitbox", "Zeigt die Trefferflächen von Mobs und Spielern, nicht durch Wände", ModuleCategory.RENDER);
    }

    /** Per-entity colour, so Health mode can tint each target by how hurt it is. */
    public int colorFor(Entity entity) {
        int rgb = switch (colorMode) {
            case MODE_RAINBOW -> ColorUtil.rainbow(rainbowSpeed);
            case MODE_HEALTH -> entity instanceof LivingEntity living && living.getMaxHealth() > 0
                    ? ColorUtil.healthGradient(living.getHealth() / living.getMaxHealth())
                    : color;
            default -> color;
        };
        if (isTarget(entity)) rgb = targetColor;
        return ColorUtil.withAlphaPercent(rgb, alpha);
    }

    /** The colour at the feet, which the one at the head runs into. */
    public int lowerColorFor(Entity entity) {
        if (!gradient || MODE_HEALTH.equals(colorMode) || isTarget(entity)) return colorFor(entity);
        return ColorUtil.withAlphaPercent(MODE_RAINBOW.equals(colorMode) ? ColorUtil.rainbow(rainbowSpeed, 0.25f) : second, alpha);
    }

    /** Whether an attack would land on it right now. */
    private boolean isTarget(Entity entity) {
        return markTarget && entity == mc.crosshairPickEntity;
    }

    /** How much of every edge is drawn from each end: all of it, or just the corners. */
    public float edgePart() { return STYLE_CORNERS.equals(style) ? 0.22f : 1f; }

    /** How dense the faces are, in percent. */
    public float getFill() { return fill; }

    /** Set up before there were styles: it keeps looking the way it was set. */
    @Override
    public void onSettingsLoaded(com.google.gson.JsonObject saved) {
        if (saved.has("Stil") || !saved.has("Color") || (color & 0xFFFFFF) == 0xf87171) return;
        style = STYLE_BOX;
        gradient = false;
        fill = 0f;
    }

    public float getLineWidth() { return lineWidth; }
    public float getRange() { return range; }
    public boolean isPlayersOnly() { return playersOnly; }
    public boolean isShowOwnHitbox() { return showOwnHitbox; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = v, List.of(STYLE_CORNERS, STYLE_BOX)),
                new EnumSetting("Color Mode", () -> colorMode, v -> colorMode = v, List.of(MODE_STATIC, MODE_HEALTH, MODE_RAINBOW)),
                new ColorSetting("Color", () -> color, v -> color = v, 0xFFf87171),
                new BooleanSetting("Verlauf", () -> gradient, v -> gradient = v, true),
                new ColorSetting("Zweite Farbe", () -> second, v -> second = v, 0xFFA78BFA),
                new SliderSetting("Füllung (%)", () -> fill, v -> fill = v, 0f, 60f, 5f, 0),
                new BooleanSetting("Ziel hervorheben", () -> markTarget, v -> markTarget = v, true),
                new ColorSetting("Zielfarbe", () -> targetColor, v -> targetColor = v, 0xFFFF4FAB),
                new SliderSetting("Opacity", () -> alpha, v -> alpha = v, 10f, 100f, 5f, 0),
                new SliderSetting("Line Width", () -> lineWidth, v -> lineWidth = v, 1f, 8f, 0.5f, 1),
                new SliderSetting("Range", () -> range, v -> range = v, 8f, 128f, 8f, 0),
                new BooleanSetting("Players Only", () -> playersOnly, v -> playersOnly = v, false),
                new BooleanSetting("Show Own", () -> showOwnHitbox, v -> showOwnHitbox = v, false),
                new SliderSetting("Rainbow Speed", () -> rainbowSpeed, v -> rainbowSpeed = v, 0.5f, 10f, 0.5f, 1)
        );
    }
}
