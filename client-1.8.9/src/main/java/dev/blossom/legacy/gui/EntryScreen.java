package dev.blossom.legacy.gui;

import dev.blossom.legacy.Draw;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** A menu of entries with petals, one settling in after the other: the main menu and the pause menu. */
abstract class EntryScreen extends Screen {
    /** FIRST is filled in the accent, ROW takes the whole width, two TILEs share it, LEAVE is the way out. */
    enum Kind { FIRST, ROW, TILE, LEAVE }

    static final int GAP = 5;

    static final class Entry {
        final String icon, label;
        final Kind kind;
        final Runnable action;
        float x, y, w, h, hover;

        Entry(String icon, String label, Kind kind, Runnable action) { this.icon = icon; this.label = label; this.kind = kind; this.action = action; }

        boolean has(float mx, float my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    final List<Entry> entries = new ArrayList<Entry>();
    private final long opened = System.currentTimeMillis();
    private long last;

    final void add(String icon, String label, Kind kind, Runnable action) { entries.add(new Entry(icon, label.replace("...", ""), kind, action)); }

    final float appear(long delay, float ms) { return Draw.spring((System.currentTimeMillis() - opened - delay) / ms); }

    final int lines() {
        int tiles = 0;
        for (Entry e : entries) if (e.kind == Kind.TILE) tiles++;
        return entries.size() - tiles + (tiles + 1) / 2;
    }

    /** Places the entries from the top down; an odd last tile takes the whole width. */
    final void stack(float x, float y, float w, float row) {
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            boolean pair = e.kind == Kind.TILE && i + 1 < entries.size() && entries.get(i + 1).kind == Kind.TILE;
            put(e, x, y, pair ? (w - GAP) / 2f : w, row);
            if (pair) put(entries.get(++i), x + (w + GAP) / 2f, y, (w - GAP) / 2f, row);
            y += row + GAP;
        }
    }

    private static void put(Entry e, float x, float y, float w, float h) { e.x = x; e.y = y; e.w = w; e.h = h; }

    final void drawEntries(int mx, int my) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            e.hover = Draw.approach(e.hover, e.has(mx, my) ? 1f : 0f, dt, 18f);
            float in = appear(40L * i, 420f), y = e.y + (1f - in) * 10f, middle = y + e.h / 2f;
            Draw.fade(in);
            boolean first = e.kind == Kind.FIRST, leave = e.kind == Kind.LEAVE;
            int tint = leave ? Draw.DANGER : Draw.accent();
            Draw.menuEntry(e.x, y, e.x + e.w, y + e.h, e.hover, tint, first);
            int text = first ? Draw.onAccent(tint) : leave ? Draw.blend(0xFFE58A86, 0xFFFFC2BF, e.hover) : Draw.INK;
            Draw.icon(e.icon, e.x + 13, middle - 5, 10, first || leave ? text : Draw.blend(tint, 0xFFFFFFFF, 0.35f * e.hover));
            // A little too long gets smaller before it is cut.
            float room = e.w - 36, size = Math.max(0.75f, Math.min(1f, room / Draw.width(e.label)));
            String label = Draw.trim(e.label, room / size + 0.5f);
            Draw.text(label, e.x + 30, middle - 3.7f * size, size, text);
            Draw.bloom(e.x, y, e.x + e.w, y + e.h, e.hover, tint, first, i % 2 == 0, e.x + 30 + Draw.width(label) * size < e.x + e.w - 19);
            Draw.fade(1f);
        }
    }

    /** Your head and name. */
    final void account(float x, float y, float strength) {
        Draw.fade(strength);
        String name = client.getSession().getUsername();
        Draw.round(x, y, x + 11, y + 11, 3, Draw.accent());
        Draw.centered(name.substring(0, 1).toUpperCase(), x + 5.5f, y + 1.8f, 1f, Draw.onAccent(Draw.accent()));
        Draw.text(name, x + 16, y + 1.8f, Draw.INK);
        Draw.fade(1f);
    }

    final float accountWidth() { return Draw.width(client.getSession().getUsername()) + 16; }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (button != 0) return;
        for (Entry e : entries) if (e.has(mx, my)) {
            client.getSoundManager().play(PositionedSoundInstance.master(new Identifier("gui.button.press"), 1f));
            e.action.run();
            return;
        }
    }
}
