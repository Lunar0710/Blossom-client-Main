package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}; this holds the style. */
public class BlockOutline extends Module {

    private int color = 0xFF60a5fa;
    private boolean gradient = true;
    private int second = 0xFFF472B6;
    private float fill = 12f;
    private boolean glide = true;
    private float alpha = 100f;
    private float lineWidth = 2f;
    private boolean rainbow = false;
    private float rainbowSpeed = 2f;

    public BlockOutline() {
        super("BlockOutline", "Farbe und Dicke des Rahmens um den anvisierten Block", ModuleCategory.RENDER);
    }

    /** Final ARGB the renderer draws with, including the alpha slider and rainbow cycling. */
    public int getOutlineColor() {
        int rgb = rainbow ? ColorUtil.rainbow(rainbowSpeed) : color;
        return ColorUtil.withAlphaPercent(rgb, alpha);
    }

    /** The colour at the block's lower edge: the second one, or a bit further round the rainbow. */
    public int getLowerColor() {
        if (!gradient) return getOutlineColor();
        return ColorUtil.withAlphaPercent(rainbow ? ColorUtil.rainbow(rainbowSpeed, 0.25f) : second, alpha);
    }

    /** How dense the faces are, in percent. */
    public float getFill() { return fill; }

    /** Whether it slides over to the next block instead of jumping there. */
    public boolean isGlide() { return glide; }

    /** Set up before there was a second colour: it stays the one that was picked. */
    @Override
    public void onSettingsLoaded(com.google.gson.JsonObject saved) {
        if (!saved.has("Verlauf") && saved.has("Color") && (color & 0xFFFFFF) != 0x60a5fa) { gradient = false; fill = 0f; }
    }

    public float getLineWidth() { return lineWidth; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Color", () -> color, v -> color = v, 0xFF60a5fa),
                new BooleanSetting("Verlauf", () -> gradient, v -> gradient = v, true),
                new ColorSetting("Zweite Farbe", () -> second, v -> second = v, 0xFFF472B6),
                new SliderSetting("Füllung (%)", () -> fill, v -> fill = v, 0f, 60f, 4f, 0),
                new BooleanSetting("Weich gleiten", () -> glide, v -> glide = v, true),
                new SliderSetting("Opacity", () -> alpha, v -> alpha = v, 10f, 100f, 5f, 0),
                new SliderSetting("Line Width", () -> lineWidth, v -> lineWidth = v, 1f, 8f, 0.5f, 1),
                new BooleanSetting("Rainbow", () -> rainbow, v -> rainbow = v, false),
                new SliderSetting("Rainbow Speed", () -> rainbowSpeed, v -> rainbowSpeed = v, 0.5f, 10f, 0.5f, 1)
        );
    }
}
