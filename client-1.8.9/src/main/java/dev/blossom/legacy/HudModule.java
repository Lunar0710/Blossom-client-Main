package dev.blossom.legacy;

import net.minecraft.client.MinecraftClient;

/** A module that draws something on the screen and can be moved around and resized. */
public abstract class HudModule extends Module {
    /** Place as a share of the free room, so it stays put when the window changes size. */
    public float fx, fy;
    private final float usualX, usualY;
    /** Size of the last drawing, before {@link #size}. */
    protected float width = 40, height = 14;
    public final Option.Slider size = slider("Size", 0.5f, 2.5f, 0.05f, 1f, "x");
    protected final Option.Toggle background = toggle("Background", true);
    protected final Option.Slider dark = slider("Background strength", 0f, 100f, 5f, 45f, "%");
    protected final Option.Slider corners = slider("Corners", 0f, 8f, 1f, 4f, "");
    protected final Option.Tint color = tint("Color", 0xFFFFFF);

    protected HudModule(String icon, String name, String description, boolean enabled, float fx, float fy) {
        super(Category.HUD, icon, name, description, enabled);
        this.fx = usualX = fx;
        this.fy = usualY = fy;
    }

    public final float w() { return width * size.value; }

    public final float h() { return height * size.value; }

    public final float x(int screenWidth) { return fx * Math.max(0, screenWidth - w()); }

    public final float y(int screenHeight) { return fy * Math.max(0, screenHeight - h()); }

    public final void moveTo(float x, float y, int screenWidth, int screenHeight) {
        fx = Draw.clamp(x / Math.max(1, screenWidth - w()));
        fy = Draw.clamp(y / Math.max(1, screenHeight - h()));
    }

    public final void home() { fx = usualX; fy = usualY; size.reset(); }

    /** Works out width and height; false when there is nothing to show. In the editor and the menu it has sample values. */
    protected abstract boolean measure(MinecraftClient mc, boolean sample);

    /** Draws at 0, 0. */
    protected abstract void draw(MinecraftClient mc, boolean sample);

    protected final int ink() { return color.value | 0xFF000000; }

    protected final void box(float x1, float y1, float x2, float y2) {
        if (background.on) Draw.round(x1, y1, x2, y2, corners.value, Math.round(dark.value * 2.55f) << 24 | 0x0A0709);
    }

    /** The whole module at its place, or in the middle of a box when {@code room} is given (x, y, w, h). */
    public final boolean show(MinecraftClient mc, int screenWidth, int screenHeight, boolean sample) {
        if (!measure(mc, sample)) return false;
        Draw.place(x(screenWidth), y(screenHeight), size.value);
        draw(mc, sample);
        Draw.reset();
        return true;
    }
}
