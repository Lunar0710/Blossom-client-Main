package dev.crystal.client.module.hud;

import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.mixin.MixinInGameHud}; this holds the style. */
public class Scoreboard extends Module {

    private int titleColor = 0xFF60a5fa;
    private int textColor = 0xFFE8E8EA;
    private int backgroundColor = 0xA01B1E26;
    private boolean showScores = true;
    private static final String RIGHT = "Rechts", LEFT = "Links";
    private String side = RIGHT;
    private float scale = 1f, position = 33f, corners = 2f;
    private boolean shadow = true;

    public Scoreboard() {
        super("Scoreboard", "Schönere Punktetafel am Rand", ModuleCategory.HUD);
        setEnabled(true);
    }

    public int getTitleColor() { return titleColor; }
    public int getTextColor() { return textColor; }
    public int getBackgroundColor() { return backgroundColor; }
    public boolean isLeft() { return LEFT.equals(side); }
    public float getScale() { return scale; }
    /** Where it is between the top (0) and the bottom (1). */
    public float getPosition() { return position / 100f; }
    public int getCorners() { return Math.round(corners); }
    public boolean hasShadow() { return shadow; }
    public boolean isShowScores() { return showScores; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Title Color", () -> titleColor, v -> titleColor = v, 0xFF60a5fa),
                new ColorSetting("Text Color", () -> textColor, v -> textColor = v, 0xFFE8E8EA),
                new ColorSetting("Background", () -> backgroundColor, v -> backgroundColor = v, 0xA01B1E26),
                new BooleanSetting("Show Scores", () -> showScores, v -> showScores = v, true),
                new SliderSetting("Scale", () -> scale, v -> scale = v, 0.5f, 1.5f, 0.05f, 2),
                new EnumSetting("Seite", () -> side, v -> side = v, List.of(RIGHT, LEFT)),
                new SliderSetting("Höhe auf dem Bildschirm (%)", () -> position, v -> position = v, 0f, 100f, 1f, 0),
                new SliderSetting("Rundung", () -> corners, v -> corners = v, 0f, 8f, 1f, 0),
                new BooleanSetting("Shadow", () -> shadow, v -> shadow = v, true)
        );
    }
}
