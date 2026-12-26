package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}; this holds the style. */
public class TNTCountdown extends Module {

    private int color = 0xFFf87171;
    private float scale = 1f;
    private boolean warns = true, background = false;
    private float range = 64f;

    public TNTCountdown() {
        super("TNTCountdown", "Zeit bis zur Explosion über gezündetem TNT", ModuleCategory.HUD);
    }

    /** The label's colour with {@code tenths} of a second left: yellow, then red for the last second when it warns. */
    public int colorAt(int tenths) { return !warns ? color : tenths > 20 ? 0xFF6FE08A : tenths > 10 ? 0xFFF4D35E : 0xFFFF5A54; }
    /** ARGB behind the label, or 0. */
    public int getBackground() { return background ? 0x80000000 : 0; }
    public double getRange() { return range; }
    public float getScale() { return scale; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Color", () -> color, v -> color = v, 0xFFf87171),
                new SliderSetting("Scale", () -> scale, v -> scale = v, 0.5f, 2f, 0.1f, 1),
                new BooleanSetting("Grün, Gelb, Rot", () -> warns, v -> warns = v, true),
                new BooleanSetting("Show Background", () -> background, v -> background = v, false),
                new SliderSetting("Range", () -> range, v -> range = v, 8f, 128f, 8f, 0)
        );
    }
}
