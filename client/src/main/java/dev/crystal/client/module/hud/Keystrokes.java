package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Rendered specially by {@link dev.crystal.client.gui.CrystalHUD} — a WASD box grid, not a single text line. */
public class Keystrokes extends HudModule {

    private int pressedColor = 0xFF5B8AF5;
    private int idleColor = 0xB0202632;
    private int pressedTextColor = 0xFFFFFFFF;
    private int idleTextColor = 0xFFAAB2C0;
    private float keySize = 14f;
    private boolean showClicks = true, space = true, cps = true, smooth = true;
    public static final int SPACE_H = 8;
    /** How far each key is lit, 0 to 1: W A S D, space, left, right. */
    private final float[] lit = new float[7];
    private final long[] litAt = new long[7];
    private float gap = 2f, corners = 2f;

    public Keystrokes() {
        super("Keystrokes", "Zeigt WASD und deine Mausklicks", 4, 200);
    }

    public boolean forward() { return Minecraft.getInstance().options.keyUp.isDown(); }
    public boolean left() { return Minecraft.getInstance().options.keyLeft.isDown(); }
    public boolean back() { return Minecraft.getInstance().options.keyDown.isDown(); }
    public boolean right() { return Minecraft.getInstance().options.keyRight.isDown(); }
    public boolean jump() { return Minecraft.getInstance().options.keyJump.isDown(); }
    public boolean attack() { return Minecraft.getInstance().options.keyAttack.isDown(); }
    public boolean use() { return Minecraft.getInstance().options.keyUse.isDown(); }

    private static final int BLUE = 0xFF5B8AF5, SLATE = 0xB0202632, GREY = 0xFFAAB2C0;
    // The clean look has its own colours as long as these are the ones the module came with.
    public int getPressedColor() { return isClean() && pressedColor == BLUE ? 0xC8FFFFFF : pressedColor; }
    public int getIdleColor() { return isClean() && idleColor == SLATE ? CLEAN_PANEL : idleColor; }
    public int getPressedTextColor() { return isClean() && pressedColor == BLUE && pressedTextColor == 0xFFFFFFFF ? 0xFF101010 : pressedTextColor; }
    public int getIdleTextColor() { return isClean() && idleTextColor == GREY ? 0xFFFFFFFF : idleTextColor; }
    public boolean showsSpace() { return space; }

    /** The mouse button's name, or its clicks per second while you click. */
    public String clicks(boolean left) {
        dev.crystal.client.util.ClickCounter.install();
        int n = cps ? dev.crystal.client.util.ClickCounter.cps(left) : 0;
        return n > 0 ? String.valueOf(n) : left ? "LMB" : "RMB";
    }

    /** Lights up at once and fades out within a tenth of a second. */
    public float lit(int key, boolean down) {
        long now = System.nanoTime();
        float passed = Math.min(0.1f, (now - litAt[key]) / 1e9f);
        litAt[key] = now;
        return lit[key] = down ? 1f : smooth ? Math.max(0f, lit[key] - passed * 10f) : 0f;
    }
    public int getKeySize() { return Math.round(keySize); }
    public int getGap() { return Math.round(gap); }
    public int getCorners() { return Math.round(corners); }
    public boolean isShowClicks() { return showClicks; }

    /** Unused — the key grid draws itself; only here to satisfy the HUD contract. */
    @Override
    public String getText() {
        return "";
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ColorSetting("Pressed Color", () -> pressedColor, v -> pressedColor = v, 0xFF5B8AF5),
                new ColorSetting("Idle Color", () -> idleColor, v -> idleColor = v, 0xB0202632),
                new ColorSetting("Pressed Text", () -> pressedTextColor, v -> pressedTextColor = v, 0xFFFFFFFF),
                new ColorSetting("Idle Text", () -> idleTextColor, v -> idleTextColor = v, 0xFFAAB2C0),
                new SliderSetting("Key Size", () -> keySize, v -> keySize = v, 10f, 24f, 1f, 0),
                new SliderSetting("Abstand", () -> gap, v -> gap = v, 0f, 8f, 1f, 0),
                new SliderSetting("Rundung", () -> corners, v -> corners = v, 0f, 12f, 1f, 0),
                new BooleanSetting("Show Clicks", () -> showClicks, v -> showClicks = v, true),
                new BooleanSetting("CPS auf den Maustasten", () -> cps, v -> cps = v, true),
                new BooleanSetting("Leertaste", () -> space, v -> space = v, true),
                new BooleanSetting("Weich ausblenden", () -> smooth, v -> smooth = v, true)
        );
    }

    @Override
    protected boolean isLine() { return false; }
}
