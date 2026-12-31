package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.TextSetting;
import dev.crystal.client.module.misc.CrystalMenu;
import dev.crystal.client.util.CombatTracker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base for every HUD element that draws as a line of text.
 *
 * Position, colour, shadow, background and scale live here so all of them are
 * adjustable on every HUD module without each one re-declaring the same six
 * settings. Subclasses supply {@link #getText()} and, if they have any,
 * {@link #getExtraSettings()}.
 */
public abstract class HudModule extends Module implements HudRenderable {

    private float x;
    private float y;
    private int textColor = 0xFFE8E8EA;
    private boolean shadow = true;
    private boolean background = false;
    private int backgroundColor = 0xFF000000;
    private float backgroundOpacity = 50f;
    private float scale = 1f;

    private String cachedText = "";
    private long cachedTextAt = 0;

    /** ~10 refreshes a second. Text that changes faster than the eye can read it isn't worth the cost. */
    private static final long TEXT_REFRESH_MS = 100;

    /**
     * What the HUD actually draws — {@link #getText()} throttled to a few
     * refreshes per second.
     *
     * getText() is called once per module per frame, and several modules build
     * their line from scratch each time (HypixelBedwars walks every scoreboard
     * entry and calls getString() on each). At high frame rates on a busy
     * server that was thousands of throwaway strings per second, which is why
     * frames got noticeably worse in multiplayer than in singleplayer.
     */
    public final String getDisplayText() {
        long now = System.currentTimeMillis();
        if (now - cachedTextAt >= TEXT_REFRESH_MS) {
            cachedTextAt = now;
            cachedText = dev.crystal.client.util.Lang.t(getText());
        }
        return cachedText;
    }

    protected HudModule(String name, String description, int defaultX, int defaultY) {
        super(name, description, ModuleCategory.HUD);
        this.x = defaultX;
        this.y = defaultY;
    }

    protected HudModule(String name, String description, ModuleCategory category, int defaultX, int defaultY) {
        super(name, description, category);
        this.x = defaultX;
        this.y = defaultY;
    }

    @Override
    public int getX() { return Math.round(x); }

    @Override
    public int getY() { return Math.round(y); }

    public void setPosition(int newX, int newY) {
        this.x = newX;
        this.y = newY;
    }

    public int getTextColor() { return textColor; }
    public boolean hasShadow() { return shadow; }
    /** Switched on, or given a colour, strength or style of its own: whoever changes those wants to see them. */
    public boolean hasBackground() { return background || backgroundColor != BLACK || backgroundOpacity != 50f || !STYLE_FLAT.equals(backgroundStyle); }

    /** Off also forgets the colour, the strength and the style, or it would be back at once. */
    private void setBackground(boolean on) {
        background = on;
        if (on) return;
        backgroundColor = BLACK;
        backgroundOpacity = 50f;
        backgroundStyle = STYLE_FLAT;
    }

    private static final int BLACK = 0xFF000000;
    private boolean usualPanel = true;
    /** Whether the Blossom and Clean looks draw their dark box while there is no background of its own. */
    public boolean hasUsualPanel() { return usualPanel; }
    public float getScale() { return scale; }
    public static final float LARGEST = 3f;
    /** Same range as the Scale slider; in fine steps, for pulling a corner. */
    public void setScale(float value) { this.scale = Math.max(0.5f, Math.min(LARGEST, Math.round(value * 50f) / 50f)); }

    /** Background colour with the opacity slider already applied. */
    public int getBackgroundColor() {
        int alpha = Math.round(Math.max(0f, Math.min(100f, backgroundOpacity)) * 2.55f);
        return (alpha << 24) | (backgroundColor & 0x00FFFFFF);
    }

    public static final String STYLE_FLAT = "Flat";
    public static final String STYLE_GLASS = "Glass";
    public static final String STYLE_NEON = "Neon";
    public static final String STYLE_PILL = "Pill";
    public static final String STYLE_GRADIENT = "Gradient";
    public static final String STYLE_SPLIT = "Split";
    public static final String STYLE_RAINBOW = "Rainbow";

    /**
     * Blossom: a small dark panel with the label ("FPS") in the accent colour.
     * Classic: the plain shadowed text every HUD line used before.
     */
    public static final String LOOK_CRYSTAL = "Blossom";
    public static final String LOOK_CLASSIC = "Classic";
    /** White text in a plain dark box, the unit behind the number, all boxes equally wide: "240 FPS". */
    public static final String LOOK_CLEAN = "Clean";
    private String look = LOOK_CRYSTAL;

    private boolean symbol = true;
    /** The Blossom look's small icon in front of the line. */
    public boolean hasSymbol() { return symbol && isCrystalLook(); }

    public boolean isCrystalLook() { return LOOK_CRYSTAL.equals(look) && !isClean(); }

    /** "HUD-Stil" in the Blossom menu makes every element clean that has no other look of its own. */
    public boolean isClean() { return LOOK_CLEAN.equals(look) || LOOK_CRYSTAL.equals(look) && CrystalMenu.cleanHud(); }

    /** How much larger the element is drawn for this moment: a number that just changed jumps. */
    public float pop() { return 1f; }

    /** Whether the clean look shows the value in its colour instead of white. */
    public boolean colouredWhenClean() { return false; }

    /** The panel behind an element that is drawn on its own, in its look. */
    public int panelColor(int usual) { return hasBackground() ? getBackgroundColor() : !usualPanel ? 0 : isClean() ? CLEAN_PANEL : usual; }
    public int panelCorners(int usual) { return isClean() ? 0 : usual; }
    public static final int CLEAN_PANEL = 0x80000000;

    private static final String ALWAYS = "Immer", FIGHT = "Nur im Kampf", PEACE = "Nur ohne Kampf";
    private String when = ALWAYS;
    /** Whether the element is on the screen right now ("Anzeigen"); the editor and the preview always show it. */
    public boolean showsNow() { return ALWAYS.equals(when) || FIGHT.equals(when) == (CombatTracker.opponent() != null); }

    private static final int LABEL_GREY = 0xFFC2C0C8, PINK = 0xFFFF4FAB;
    private boolean labels = true, capitals = false, ownSymbolColor = false, border = false;
    private String ownLabel = "";
    private int labelColor = LABEL_GREY, symbolColor = PINK, borderColor = PINK;
    private float padding = 0f, corners = 3f;

    public boolean showsLabels() { return labels; }
    /** What stands in place of the element's first label, or empty for its own. */
    public String ownLabel() { return ownLabel.trim(); }
    public boolean inCapitals() { return capitals; }
    public int labelColor() { return labelColor; }
    /** The symbol's own colour, or 0 for the theme's. */
    public int symbolColor() { return ownSymbolColor ? symbolColor : 0; }
    /** The colour of the line around the panel, or 0 for none. */
    public int borderColor() { return border ? borderColor : 0; }
    public int padding() { return Math.round(padding); }
    public int corners() { return Math.round(corners); }

    /** Whether this element is a line of text, for which the settings above are made. Those drawn on their own say no. */
    protected boolean isLine() { return true; }

    private String backgroundStyle = STYLE_FLAT;
    private boolean chroma = false;

    public String getEffectiveStyle() { return backgroundStyle; }

    /**
     * Text colour for this frame. Chroma cycles the hue, offset by the
     * module's position so a column of HUD lines reads as a gradient, not a blink.
     */
    public int getEffectiveTextColor() {
        if (!chroma) return textColor;
        long period = 4000;
        float hue = ((System.currentTimeMillis() + (long) (y * 12 + x * 4)) % period) / (float) period;
        return 0xFF000000 | dev.crystal.client.util.ColorUtil.hsbToRgb(hue, 0.55f, 1f);
    }

    /**
     * A colour for the value part of "Label: value" that says at a glance
     * whether it is good (green), so-so (yellow) or bad (red), or null to use
     * the text colour. Only used while "Ampelfarben" is on.
     */
    public Integer valueColor() { return null; }

    /** 0 to 1 draws a small bar behind the value (memory); below 0 there is none. */
    public float share() { return -1f; }

    private boolean trafficLight = true;
    public boolean trafficLight() { return trafficLight; }
    protected void setTrafficLight(boolean on) { trafficLight = on; }

    /** A small image drawn in front of the text (for example a server logo), or null for none. */
    public net.minecraft.resources.Identifier getIcon() {
        return null;
    }

    /** Settings unique to this module — merged after the shared ones. Empty by default. */
    protected List<Setting<?>> getExtraSettings() {
        return Collections.emptyList();
    }

    @Override
    public final List<Setting<?>> getSettings() {
        List<Setting<?>> all = new ArrayList<>(getExtraSettings());
        all.add(new EnumSetting("Look", () -> look, v -> look = v, List.of(LOOK_CRYSTAL, LOOK_CLEAN, LOOK_CLASSIC)));
        all.add(new BooleanSetting("Symbol", () -> symbol, v -> symbol = v, true));
        if (!(this instanceof FpsBench)) all.add(new EnumSetting("Anzeigen", () -> when, v -> when = v, List.of(ALWAYS, FIGHT, PEACE)));
        all.add(new SliderSetting("X", () -> x, v -> x = v, 0f, 1920f, 1f, 0));
        all.add(new SliderSetting("Y", () -> y, v -> y = v, 0f, 1080f, 1f, 0));
        all.add(new ColorSetting("Text Color", () -> textColor, v -> textColor = v, 0xFFE8E8EA));
        all.add(new SliderSetting("Scale", () -> scale, v -> scale = v, 0.5f, LARGEST, 0.1f, 1));
        all.add(new BooleanSetting("Shadow", () -> shadow, v -> shadow = v, true));
        all.add(new BooleanSetting("Background", this::hasBackground, this::setBackground, false));
        if (isLine()) {
            all.add(new SliderSetting("Innenabstand", () -> padding, v -> padding = v, 0f, 8f, 1f, 0));
            all.add(new SliderSetting("Rundung", () -> corners, v -> corners = v, 0f, 8f, 1f, 0));
            all.add(new BooleanSetting("Rand", () -> border, v -> border = v, false));
            all.add(new ColorSetting("Randfarbe", () -> borderColor, v -> borderColor = v, PINK));
            all.add(new BooleanSetting("Beschriftung", () -> labels, v -> labels = v, true));
            all.add(new TextSetting("Eigene Beschriftung", () -> ownLabel, v -> ownLabel = v, "", 20));
            all.add(new ColorSetting("Farbe der Beschriftung", () -> labelColor, v -> labelColor = v, LABEL_GREY));
            all.add(new BooleanSetting("Eigene Symbolfarbe", () -> ownSymbolColor, v -> ownSymbolColor = v, false));
            all.add(new ColorSetting("Symbolfarbe", () -> symbolColor, v -> symbolColor = v, PINK));
            all.add(new BooleanSetting("Großbuchstaben", () -> capitals, v -> capitals = v, false));
        }
        // Only for elements that have a good/bad value (Ping, FPS, TPS).
        try {
            if (getClass().getMethod("valueColor").getDeclaringClass() != HudModule.class) {
                all.add(new BooleanSetting("Ampelfarben", () -> trafficLight, v -> trafficLight = v, true));
            }
        } catch (NoSuchMethodException ignored) { }
        all.add(new ColorSetting("BG Color", () -> backgroundColor, v -> backgroundColor = v, BLACK));
        all.add(new SliderSetting("BG Opacity", () -> backgroundOpacity, v -> backgroundOpacity = v, 0f, 100f, 5f, 0));
        all.add(new EnumSetting("BG Style", () -> backgroundStyle, v -> backgroundStyle = v, List.of(STYLE_FLAT, STYLE_GLASS, STYLE_NEON, STYLE_PILL, STYLE_GRADIENT, STYLE_SPLIT, STYLE_RAINBOW)));
        all.add(new BooleanSetting("Dunkler Kasten vom Look", () -> usualPanel, v -> usualPanel = v, true));
        all.add(new BooleanSetting("Chroma Text", () -> chroma, v -> chroma = v, false));
        return all;
    }
}
