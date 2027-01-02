package dev.blossom.legacy;

import net.minecraft.client.MinecraftClient;

import java.util.Collections;
import java.util.List;

/** A box with one or more lines of text. */
public abstract class TextHud extends HudModule {
    private List<String> lines = Collections.emptyList();
    protected final Option.Toggle shadow = toggle("Text shadow", true);

    protected TextHud(String icon, String name, String description, boolean enabled, float fx, float fy) {
        super(icon, name, description, enabled, fx, fy);
    }

    /** The lines, empty to draw nothing. */
    protected abstract List<String> lines(MinecraftClient mc, boolean sample);

    @Override
    protected boolean measure(MinecraftClient mc, boolean sample) {
        lines = lines(mc, sample);
        float widest = 0;
        for (String line : lines) widest = Math.max(widest, Draw.width(line));
        width = (float) Math.ceil(widest) + 10;
        height = lines.size() * 11 + 4;
        return !lines.isEmpty();
    }

    @Override
    protected void draw(MinecraftClient mc, boolean sample) {
        box(0, 0, width, height);
        // On the right half of the screen the lines end together.
        for (int i = 0; i < lines.size(); i++) {
            float x = fx > 0.6f && lines.size() > 1 ? width - 5 - Draw.width(lines.get(i)) : 5;
            line(lines.get(i), x, 3.5f + i * 11, ink());
        }
    }

    protected final void line(String text, float x, float y, int color) {
        if (shadow.on) Draw.shadowed(text, x, y, 1f, color);
        else Draw.text(text, x, y, color);
    }
}
