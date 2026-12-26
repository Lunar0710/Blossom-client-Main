package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.mixin.MixinInGameHud}; this holds the style. */
public class Titles extends Module {

    private int titleColor = 0xFFFFFFFF;
    private int subtitleColor = 0xFFAAAAAA;
    private float scale = 1f, position = 50f, opacity = 100f;
    private boolean showSubtitle = true;

    public Titles() {
        super("Titles", "Schönere Darstellung der großen Server-Titel", ModuleCategory.RENDER);
    }

    public int getTitleColor() { return titleColor; }
    public int getSubtitleColor() { return subtitleColor; }
    /** Where it is between the top (0) and the bottom (1). */
    public float getPosition() { return position / 100f; }
    public float getOpacity() { return opacity / 100f; }
    public boolean isShowSubtitle() { return showSubtitle; }
    public float getScale() { return scale; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Title Color", () -> titleColor, v -> titleColor = v, 0xFFFFFFFF),
                new ColorSetting("Subtitle Color", () -> subtitleColor, v -> subtitleColor = v, 0xFFAAAAAA),
                new SliderSetting("Scale", () -> scale, v -> scale = v, 0.5f, 2f, 0.1f, 1),
                new SliderSetting("Höhe auf dem Bildschirm (%)", () -> position, v -> position = v, 10f, 90f, 5f, 0),
                new SliderSetting("Opacity", () -> opacity, v -> opacity = v, 20f, 100f, 5f, 0),
                new BooleanSetting("Untertitel zeigen", () -> showSubtitle, v -> showSubtitle = v, true)
        );
    }
}
