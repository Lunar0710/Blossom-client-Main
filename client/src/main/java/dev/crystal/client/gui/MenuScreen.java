package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * What the main menu and the pause menu share: one wide row filled in the
 * accent, wide rows, and tiles two by two, each with its icon.
 *
 * Drawn by hand rather than as widgets: widget rendering is final from 1.21.11
 * on, and these need their own hover and theme colours.
 */
abstract class MenuScreen extends Screen {

    static final int GAP = 5;

    /** FIRST is filled in the accent, ROW and TILE are quiet, LEAVE is the way out. */
    enum Kind { FIRST, ROW, TILE, LEAVE }

    static final class Entry {
        final String icon;
        final Component label;
        final Kind kind;
        final Runnable action;
        int x, y, w, h;
        float hover;

        Entry(String icon, Component label, Kind kind, Runnable action) {
            this.icon = icon; this.label = label; this.kind = kind; this.action = action;
        }

        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    final List<Entry> entries = new ArrayList<>();
    long openedAt;
    private long lastFrame;

    MenuScreen(Component title) {
        super(title);
    }

    void add(String icon, Component label, Kind kind, Runnable action) {
        entries.add(new Entry(icon, label, kind, action));
    }

    /** How high the entries get at {@code row} pixels a row. */
    int stackHeight(int row) {
        int tiles = (int) entries.stream().filter(e -> e.kind == Kind.TILE).count();
        int lines = entries.size() - tiles + (tiles + 1) / 2;
        return lines * (row + GAP) - GAP;
    }

    /** Places the entries from the top down; tiles go side by side, an odd last one takes the whole width. */
    void stack(int x, int y, int w, int row) {
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            boolean pair = e.kind == Kind.TILE && i + 1 < entries.size() && entries.get(i + 1).kind == Kind.TILE;
            place(e, x, y, pair ? (w - GAP) / 2 : w, row);
            if (pair) {
                int left = (w - GAP) / 2 + GAP;
                place(entries.get(++i), x + left, y, w - left, row);
            }
            y += row + GAP;
        }
    }

    private static void place(Entry e, int x, int y, int w, int h) { e.x = x; e.y = y; e.w = w; e.h = h; }

    /** Draws the entries, one settling in after the other. */
    void drawEntries(GuiGraphics ctx, int mouseX, int mouseY, int accent) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            e.hover = GuiRender.approach(e.hover, e.contains(mouseX, mouseY) ? 1f : 0f, dt, 18f);
            float appear = Math.max(0f, Math.min(1f, GuiRender.spring((now - openedAt - 40L * i) / 420f)));
            draw(ctx, e, appear, accent);
        }
    }

    private static void draw(GuiGraphics ctx, Entry e, float appear, int accent) {
        boolean first = e.kind == Kind.FIRST, leave = e.kind == Kind.LEAVE;
        int tint = leave ? PanelScreen.COL_DANGER : accent;
        int fill = first ? GuiRender.blend(accent, 0xFFFFFFFF, 0.16f * e.hover)
                : GuiRender.blend(GuiRender.tone(tint, leave ? 0.03f : 0.09f), GuiRender.tone(tint, 0.24f), e.hover);
        int line = GuiRender.blend(GuiRender.tone(tint, 0.24f), GuiRender.tone(tint, 0.75f), e.hover);
        int text = first ? GuiRender.onAccent(accent) : leave ? GuiRender.blend(0xFFE58A86, 0xFFFFC2BF, e.hover) : GuiRender.INK;
        int icon = first ? text : leave ? text : GuiRender.blend(accent, 0xFFFFFFFF, 0.35f * e.hover);
        int a = Math.round(255 * appear), x2 = e.x + e.w, y2 = e.y + e.h, r = Math.min(8, e.h / 2);

        GuiRender.roundedRect(ctx, e.x, e.y, x2, y2, r, GuiRender.withAlpha(fill, Math.round(a * (first ? 1f : 0.94f))));
        if (!first) GuiRender.roundedOutline(ctx, e.x, e.y, x2, y2, r, GuiRender.withAlpha(line, a));

        int size = 10, room = e.w - 34;
        String label = GuiRender.trimToWidth(e.label.getString().replace("...", "").replace("…", ""), room);
        int cy = e.y + e.h / 2;
        GuiRender.icon(ctx, e.icon, e.x + 10, cy - size / 2, size, GuiRender.withAlpha(icon, a));
        GuiRender.text(ctx, label, e.x + 26, cy - 4, GuiRender.withAlpha(text, a));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (Entry e : entries) {
                if (!e.contains(click.x(), click.y())) continue;
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
                e.action.run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    static int accent() {
        return CrystalClient.getInstance().getThemeManager().getAccent();
    }
}
