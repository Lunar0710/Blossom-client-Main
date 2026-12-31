package dev.crystal.client.module.render;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crystal.client.gui.SetupScreen;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Closer for as long as the key is held (or until it is pressed again). The field of view is
 * changed in {@link dev.crystal.client.util.FovControl}, which also asks once a frame whether the
 * key is down.
 *
 * While zoomed, the scroll wheel zooms further in (up) or out (down) instead of
 * switching hotbar slots (see MixinMouseScroll). That only changes the current
 * zoom; the Factor setting is where each zoom starts.
 */
public class Zoom extends Module {
    private static final double MIN_FACTOR = 1.5;
    private static final double MAX_FACTOR = 50.0;
    private static final int DEFAULT_KEY = GLFW.GLFW_KEY_C;

    /** By how many percent each wheel notch zooms further. */
    private float scrollStep = 20f;

    private int key = DEFAULT_KEY;
    private boolean hold = true, remember = false, cinematic = false, showFactor = true;
    private double factor = 4.0;
    private boolean smooth = true;
    private float speed = 14f;
    private boolean lowerSensitivity = true;
    private boolean scrollToZoom = true;

    private boolean zooming, keyDown, toggled, cameraBefore, warned;

    /** Zoom in effect right now; starts at {@link #factor} and follows the wheel. */
    private double currentFactor = factor;
    private double previousSensitivity;
    /** Whether this zoom lowered the sensitivity, so only a real saved value is ever restored. */
    private boolean sensitivityLowered = false;

    public Zoom() {
        super("Zoom", "Taste halten (C) und du siehst näher heran, das Mausrad zoomt weiter", ModuleCategory.RENDER);
        setEnabled(true);
    }

    public boolean isZooming() { return zooming; }
    public double getFactor() { return zooming ? currentFactor : factor; }
    public boolean isScrollToZoom() { return scrollToZoom; }
    public boolean isSmooth() { return smooth; }
    /** How fast the view follows, per second. */
    public float getSpeed() { return speed; }

    /** Once a frame: whether the key asks for a zoom, and what comes with its beginning and end. */
    public void update() {
        Minecraft mc = Minecraft.getInstance();
        boolean shown = SetupScreen.shows(this), down = false;
        if (isEnabled() && mc.player != null && mc.screen == null && key != GLFW.GLFW_KEY_UNKNOWN) {
            down = dev.crystal.client.util.Keys.down(mc, key);
            if (down && !keyDown && freeKey(mc, "zoom") && !warned) {
                mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal("Eine andere Mod hatte ihren Zoom auf derselben Taste, jetzt zoomt Blossom"), true);
                warned = true;
            }
        }
        if (down && !keyDown) toggled = !toggled;
        if (hold || !isEnabled() || mc.player == null) toggled = false;
        keyDown = down;
        boolean want = isEnabled() && (hold ? down : toggled) || shown;
        // While it is being set, the slider is what counts.
        if (shown) currentFactor = factor;
        if (want == zooming) return;
        zooming = want;
        if (want) {
            if (!remember) currentFactor = factor;
            applySensitivity();
            cameraBefore = mc.options.smoothCamera;
            if (cinematic) mc.options.smoothCamera = true;
        } else end();
    }

    /**
     * Another mod's zoom on the same key gives it up, or both would zoom at once. Some (Essential) put
     * themselves on C without it showing in the game's own list, so asking the player to clear it is no help.
     * Whatever else is on the key may stay: one key may do several things.
     */
    public boolean freeKey(Minecraft mc, String word) {
        boolean freed = false;
        for (var mapping : mc.options.keyMappings) {
            if (mapping.isUnbound() || !mapping.getName().toLowerCase(Locale.ROOT).contains(word)) continue;
            for (int k = GLFW.GLFW_KEY_SPACE; k < dev.crystal.client.util.Keys.MOUSE; k++) {
                if (!dev.crystal.client.util.Keys.has(key, k) || !mapping.saveString().equals(InputConstants.Type.KEYSYM.getOrCreate(k).getName())) continue;
                dev.crystal.client.CrystalClient.LOGGER.info("[Blossom] Zoom takes its key from {}", mapping.getName());
                mapping.setDown(false);
                mapping.setKey(InputConstants.UNKNOWN);
                freed = true;
                break;
            }
        }
        if (freed) {
            net.minecraft.client.KeyMapping.resetMapping();
            mc.options.save();
        }
        return freed;
    }

    private void end() {
        restoreSensitivity();
        Minecraft mc = Minecraft.getInstance();
        if (cinematic && mc.options != null) mc.options.smoothCamera = cameraBefore;
    }

    /** One wheel step: positive zooms in, negative zooms out. */
    public void scroll(double amount) {
        if (amount == 0) return;
        double step = 1 + scrollStep / 100;
        currentFactor = clamp(amount > 0 ? currentFactor * step : currentFactor / step);
        applySensitivity();
    }

    @Override
    public void onDisable() {
        toggled = false;
        if (!zooming) return;
        zooming = false;
        end();
    }

    /** How far, small under the crosshair. */
    public void drawFactor(GuiGraphics ctx) {
        if (!zooming || !showFactor) return;
        String text = String.format(Locale.ROOT, "%.1f×", currentFactor);
        var font = Minecraft.getInstance().font;
        ctx.drawString(font, text, (ctx.guiWidth() - font.width(text)) / 2, ctx.guiHeight() / 2 + 8, 0xCCFFFFFF, true);
    }

    /** Puts back the sensitivity from before the zoom, if this zoom changed it. */
    public void restoreSensitivity() {
        var options = Minecraft.getInstance().options;
        if (!sensitivityLowered || options == null) return;
        options.sensitivity().set(previousSensitivity);
        sensitivityLowered = false;
    }

    /**
     * Aim slows down in step with the zoom, so a far zoom stays controllable.
     * The original value is captured the first time only; switching "Lower
     * Sensitivity" on mid-zoom used to "restore" an uncaptured 0 afterwards and
     * left the mouse unable to turn.
     */
    private void applySensitivity() {
        var options = Minecraft.getInstance().options;
        if (options == null || !zooming) return;
        if (!lowerSensitivity) {
            restoreSensitivity();
            return;
        }
        if (!sensitivityLowered) {
            previousSensitivity = options.sensitivity().get();
            sensitivityLowered = true;
        }
        options.sensitivity().set(Math.max(0.0, previousSensitivity / currentFactor));
    }

    private static double clamp(double f) {
        return Math.max(MIN_FACTOR, Math.min(MAX_FACTOR, f));
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new KeybindSetting("Zoom-Taste", () -> key, v -> { key = v; warned = false; }, DEFAULT_KEY),
                new BooleanSetting("Taste halten", () -> hold, v -> hold = v, true),
                new SliderSetting("Factor", () -> (float) factor, v -> factor = v, 1.5f, 10f, 0.5f),
                new BooleanSetting("Smooth Zoom", () -> smooth, v -> smooth = v, true),
                new SliderSetting("Zoom-Tempo", () -> speed, v -> speed = v, 4f, 30f, 1f, 0),
                new BooleanSetting("Scroll To Zoom", () -> scrollToZoom, v -> scrollToZoom = v, true),
                new SliderSetting("Mausrad-Schritt (%)", () -> scrollStep, v -> scrollStep = v, 5f, 60f, 5f, 0),
                new BooleanSetting("Letzten Zoom merken", () -> remember, v -> remember = v, false),
                new BooleanSetting("Zoom-Stufe anzeigen", () -> showFactor, v -> showFactor = v, true),
                new BooleanSetting("Lower Sensitivity", () -> lowerSensitivity, v -> { lowerSensitivity = v; applySensitivity(); }, true),
                new BooleanSetting("Kamera gleitet beim Zoomen", () -> cinematic, v -> cinematic = v, false)
        );
    }
}
