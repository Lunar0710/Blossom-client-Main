package dev.crystal.client.module.misc;

import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/** The actual drawing happens in {@link dev.crystal.client.mixin.MixinInGameHud} — this just holds the style settings it reads. */
public class ActionBarDisplay extends Module {

    private int textColor = 0xFFFFFFFF;
    private boolean showBackground = true, shadow = true;
    private float backgroundOpacity = 50f, scale = 1f, lift = 0f, corners = 2f;

    public ActionBarDisplay() {
        super("ActionBar", "Schönere Darstellung der Meldungen über der Hotbar", ModuleCategory.MISC);
    }

    public int getTextColor() { return textColor; }
    public float getBackgroundOpacity() { return backgroundOpacity / 100f; }
    public float getScale() { return scale; }
    /** How much higher than usual it is. */
    public int getLift() { return Math.round(lift); }
    public int getCorners() { return Math.round(corners); }
    public boolean hasShadow() { return shadow; }
    public boolean isShowBackground() { return showBackground; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Text Color", () -> textColor, v -> textColor = v, 0xFFFFFFFF),
                new BooleanSetting("Show Background", () -> showBackground, v -> showBackground = v, true),
                new SliderSetting("Background Opacity", () -> backgroundOpacity, v -> backgroundOpacity = v, 0f, 100f, 5f, 0),
                new SliderSetting("Rundung", () -> corners, v -> corners = v, 0f, 8f, 1f, 0),
                new SliderSetting("Scale", () -> scale, v -> scale = v, 0.5f, 2f, 0.1f, 1),
                new SliderSetting("Höher", () -> lift, v -> lift = v, -20f, 150f, 5f, 0),
                new BooleanSetting("Shadow", () -> shadow, v -> shadow = v, true)
        );
    }
}
