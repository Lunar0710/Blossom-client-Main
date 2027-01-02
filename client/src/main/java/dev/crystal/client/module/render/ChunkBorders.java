package dev.crystal.client.module.render;

import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}; this holds the style. */
public class ChunkBorders extends Module {

    private static final String STYLE_GRID = "Gitter", STYLE_COLUMN = "Säule";

    private String style = STYLE_GRID;
    private int second = 0xFFFF4FAB;
    private float reach = 24f;
    private int color = 0xFFfacc15;
    private float alpha = 70f;
    private float lineWidth = 2f;

    public ChunkBorders() {
        super("ChunkBorders", "Zeigt die Grenzen des Chunks, in dem du stehst", ModuleCategory.RENDER);
    }

    public int getBorderColor() { return ColorUtil.withAlphaPercent(color, alpha); }
    /** Where one 16 block section meets the next. */
    public int getSectionColor() { return ColorUtil.withAlphaPercent(second, alpha); }

    /** A grid on the chunk's walls around your height, instead of one box from bedrock to the sky. */
    public boolean isGrid() { return STYLE_GRID.equals(style); }

    /** How many blocks above and below you the grid reaches; it fades towards its ends. */
    public float getReach() { return reach; }

    /** Set up before there was a grid: the column stays. */
    @Override
    public void onSettingsLoaded(com.google.gson.JsonObject saved) {
        if (!saved.has("Stil") && saved.has("Color") && (color & 0xFFFFFF) != 0xfacc15) style = STYLE_COLUMN;
    }

    public float getLineWidth() { return lineWidth; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = v, List.of(STYLE_GRID, STYLE_COLUMN)),
                new ColorSetting("Color", () -> color, v -> color = v, 0xFFfacc15),
                new ColorSetting("Farbe alle 16 Blöcke", () -> second, v -> second = v, 0xFFFF4FAB),
                new SliderSetting("Höhe", () -> reach, v -> reach = v, 8f, 64f, 4f, 0),
                new SliderSetting("Opacity", () -> alpha, v -> alpha = v, 10f, 100f, 5f, 0),
                new SliderSetting("Line Width", () -> lineWidth, v -> lineWidth = v, 1f, 8f, 0.5f, 1)
        );
    }
}
