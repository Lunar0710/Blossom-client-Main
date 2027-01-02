package dev.blossom.legacy.wear;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Every emote by name, and yourself doing the one under the mouse. */
public final class EmoteMenu extends Screen {
    private static final int HEAD = 40, SIDE = 118, PAD = 12, ROW = 22, GAP = 5;

    private final long opened = System.currentTimeMillis();
    private String search = "";
    private float scroll, wanted, mx, my, w, h, left, top, tw;
    private int columns;
    private long last;
    private List<Emote> shown = new ArrayList<Emote>();

    public EmoteMenu() { find(""); }

    /** "MIC_DROP" is shown as "Mic drop". */
    private static String name(Emote emote) {
        String all = emote.name().replace('_', ' ');
        return all.charAt(0) + all.substring(1).toLowerCase(Locale.ROOT);
    }

    /** What is left of the list with these words; also for the test. */
    public void find(String words) {
        search = words;
        scroll = wanted = 0;
        List<Emote> found = new ArrayList<Emote>();
        for (Emote e : Emote.values()) if (name(e).toLowerCase(Locale.ROOT).contains(words.trim().toLowerCase(Locale.ROOT))) found.add(e);
        shown = found;
        if (!found.isEmpty()) Acting.preview(found.get(0));
    }

    @Override public void init() { Keyboard.enableRepeatEvents(true); }

    @Override public void removed() { Keyboard.enableRepeatEvents(false); }

    @Override public boolean shouldPauseGame() { return false; }

    /** Where in the list the mouse is; -1 beside it. */
    private int under() {
        if (mx < SIDE + PAD || my < HEAD || my > h - 4) return -1;
        float x = mx - SIDE - PAD, y = my - HEAD - 4 + scroll;
        int column = (int) (x / (tw + GAP)), row = (int) (y / (ROW + GAP)), at = row * columns + column;
        return y < 0 || column >= columns || x % (tw + GAP) > tw || y % (ROW + GAP) > ROW || at >= shown.size() ? -1 : at;
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1e9f), in = Draw.spring((System.currentTimeMillis() - opened) / 180f);
        last = now;
        Draw.begin();
        Draw.fill(0, 0, width, height, Math.round(0x40 * in) << 24 | 0x050506);
        Draw.fade(in);
        float gui = client.width / (float) width, ui = Math.max(client.height < 640 ? 1.5f : 2f, Math.round(client.height / 540f)) / gui;
        w = Math.min(width / ui - 24, 470);
        h = Math.min(height / ui - 24, 270);
        left = (width - w * ui) / 2f;
        top = (height - h * ui) / 2f + (1f - in) * 8f;
        mx = (Mouse.getX() / gui - left) / ui;
        my = ((client.height - 1 - Mouse.getY()) / gui - top) / ui;
        scroll = Draw.approach(scroll, wanted, dt, 20f);
        float inner = w - SIDE - 2 * PAD;
        columns = Math.max(1, (int) ((inner + GAP) / (100 + GAP)));
        tw = (inner - (columns - 1) * GAP) / columns;

        Draw.place(left, top, ui);
        Draw.surface(0, 0, w, h, 14);
        Draw.bold("Emotes", SIDE + PAD, 14, 1.2f, Draw.INK);
        float sx = SIDE + PAD + 62, sx2 = w - PAD;
        Draw.pill(sx, 10, sx2, 28, 0x33000000);
        Draw.pillOutline(sx, 10, sx2, 28, search.isEmpty() ? Draw.alpha(Draw.accent(), 0x59) : Draw.accent());
        Draw.icon("search", sx + 6, 15, 8, Draw.MUTED);
        Draw.text(search.isEmpty() ? "Just type to search " + Emote.values().length + " emotes" : search + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), sx + 18, 15.3f, search.isEmpty() ? Draw.MUTED : Draw.INK);

        int over = under();
        if (over >= 0) Acting.preview(shown.get(over));
        Draw.clip(SIDE, HEAD, w - 1, h - 1);
        if (shown.isEmpty()) Draw.text("No emote is called that.", SIDE + PAD + 2, HEAD + 8, Draw.MUTED);
        for (int i = 0; i < shown.size(); i++) {
            float x = SIDE + PAD + i % columns * (tw + GAP), y = HEAD + 4 + i / columns * (ROW + GAP) - scroll;
            if (y + ROW < HEAD || y > h) continue;
            Draw.round(x, y, x + tw, y + ROW, 7, i == over ? Draw.alpha(Draw.accent(), 0x4D) : 0x40000000);
            Draw.outline(x, y, x + tw, y + ROW, 7, i == over ? Draw.accent() : 0x1CFFFFFF);
            Draw.centered(Draw.trim(name(shown.get(i)), tw - 10), x + tw / 2f, y + 7.3f, 1f, i == over ? 0xFFFFFFFF : Draw.INK);
        }
        Draw.unclip();
        float content = 8 + PAD + (shown.size() + columns - 1) / columns * (ROW + GAP), most = Math.max(0, content - (h - HEAD));
        wanted = Math.max(0, Math.min(most, wanted));
        if (most > 0) {
            float track = h - HEAD - 8, thumb = Math.max(18, track * (h - HEAD) / content), y = HEAD + 4 + (track - thumb) * Draw.clamp(scroll / most);
            Draw.pill(w - 5, y, w - 2, y + thumb, 0x33FFFFFF);
        }
        Draw.round(8, 8, SIDE, h - 8, 10, 0x40000000);
        Draw.outline(8, 8, SIDE, h - 8, 10, 0x16FFFFFF);
        Draw.reset();
        Draw.fade(1f);
        if (in > 0.6f && !shown.isEmpty()) Acting.drawPreview(left + (8 + SIDE) / 2f * ui, top + (h - 58) * ui, 58 * ui, 20f);
    }

    private void close() {
        client.setScreen(null);
        client.closeScreen();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        int at = under();
        if (at >= 0) {
            Emote emote = shown.get(at);
            close();
            Acting.play(emote);
        } else if (mx < 0 || my < 0 || mx > w || my > h) close();
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) wanted -= Math.signum(wheel) * 40;
    }

    @Override
    protected void keyPressed(char typed, int code) {
        if (code == Keyboard.KEY_ESCAPE) { if (search.isEmpty()) close(); else find(""); }
        else if (code == Keyboard.KEY_RETURN && !shown.isEmpty()) { Emote emote = shown.get(0); close(); Acting.play(emote); }
        else if (code == Keyboard.KEY_BACK) { if (!search.isEmpty()) find(search.substring(0, search.length() - 1)); }
        else if (typed >= ' ' && typed != 127 && search.length() < 24) find(search + typed);
    }
}
