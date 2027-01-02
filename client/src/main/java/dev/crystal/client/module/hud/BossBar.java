package dev.crystal.client.module.hud;

import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.mixin.MixinBossBarHud}; this holds the style. */
public class BossBar extends Module {

    private int barColor = 0xFFf87171;
    private int backgroundColor = 0xFF1B1E26;
    private boolean showPercent = true, showName = true, bossColor = false;
    private int textColor = 0xFFFFFFFF;
    private float width = 200f, height = 8f, top = 12f, corners = 2f;

    public BossBar() {
        super("BossBar", "Schönere Lebensleiste für Bosse", ModuleCategory.HUD);
    }

    public int getBarColor() { return barColor; }
    public int getBackgroundColor() { return backgroundColor; }
    public boolean isShowName() { return showName; }
    /** Whether the bar takes the colour the server gave it. */
    public boolean isBossColor() { return bossColor; }
    public static int colorOf(net.minecraft.world.BossEvent.BossBarColor color) {
        return switch (color) {
            case PINK -> 0xFFF25CC4;
            case BLUE -> 0xFF3FA9F5;
            case RED -> 0xFFE5484D;
            case GREEN -> 0xFF4CD964;
            case YELLOW -> 0xFFF2D024;
            case PURPLE -> 0xFF9B5DE5;
            default -> 0xFFF4F4F5;
        };
    }
    public int getTextColor() { return textColor; }
    public int getWidth() { return Math.round(width); }
    public int getHeight() { return Math.round(height); }
    public int getTop() { return Math.round(top); }
    public int getCorners() { return Math.round(corners); }
    public boolean isShowPercent() { return showPercent; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Bar Color", () -> barColor, v -> barColor = v, 0xFFf87171),
                new ColorSetting("Background", () -> backgroundColor, v -> backgroundColor = v, 0xFF1B1E26),
                new BooleanSetting("Show Percent", () -> showPercent, v -> showPercent = v, true),
                new BooleanSetting("Farbe vom Boss", () -> bossColor, v -> bossColor = v, false),
                new BooleanSetting("Name zeigen", () -> showName, v -> showName = v, true),
                new ColorSetting("Text Color", () -> textColor, v -> textColor = v, 0xFFFFFFFF),
                new SliderSetting("Width", () -> width, v -> width = v, 80f, 320f, 10f, 0),
                new SliderSetting("Höhe", () -> height, v -> height = v, 3f, 16f, 1f, 0),
                new SliderSetting("Rundung", () -> corners, v -> corners = v, 0f, 8f, 1f, 0),
                new SliderSetting("Abstand oben", () -> top, v -> top = v, 2f, 80f, 2f, 0)
        );
    }
}
