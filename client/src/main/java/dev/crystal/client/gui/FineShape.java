package dev.crystal.client.gui;

import java.util.function.IntBinaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small shapes at the crosshair, built from squares of whole screen pixels: finer than Minecraft's
 * own pixels, sharp at every GUI scale and exactly in the middle.
 */
public final class FineShape {

    /** Shapes are SIZE x SIZE squares, the middle one on the centre of the screen. */
    public static final int SIZE = 41, MIDDLE = SIZE / 2;

    private FineShape() {}

    /** How many screen pixels one square is wide: always an even number, so it sits in the middle. */
    private static int pixels() {
        return Math.max(1, Math.round(Minecraft.getInstance().getWindow().getHeight() / 1080f)) * 2;
    }

    /** {@code color} gives the colour for a column and a row, 0 for nothing. Neighbours of one colour are drawn in one go. */
    public static void draw(GuiGraphics ctx, float cx, float cy, float scale, IntBinaryOperator color) {
        float one = Math.max(1, Math.round(pixels() * scale)) / (float) Minecraft.getInstance().getWindow().getGuiScale();
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        ctx.pose().scale(one / 2f, one / 2f);
        for (int y = 0; y < SIZE; y++) {
            int from = 0, last = 0;
            for (int x = 0; x <= SIZE; x++) {
                int c = x == SIZE ? 0 : color.applyAsInt(x, y);
                if (c == last) continue;
                if (last != 0) ctx.fill((from - MIDDLE) * 2 - 1, (y - MIDDLE) * 2 - 1, (x - MIDDLE) * 2 - 1, (y - MIDDLE) * 2 + 1, last);
                from = x;
                last = c;
            }
        }
        ctx.pose().popMatrix();
    }

    /** The exact middle of the game window in GUI units; half a GUI pixel beside guiWidth() / 2 on some sizes. */
    public static float centerX() { var w = Minecraft.getInstance().getWindow(); return w.getWidth() / 2f / (float) w.getGuiScale(); }
    public static float centerY() { var w = Minecraft.getInstance().getWindow(); return w.getHeight() / 2f / (float) w.getGuiScale(); }
}
