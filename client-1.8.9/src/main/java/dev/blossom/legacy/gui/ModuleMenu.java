package dev.blossom.legacy.gui;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import dev.blossom.legacy.HudModule;
import dev.blossom.legacy.Module;
import dev.blossom.legacy.Option;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Right shift: every module as a tile, with its settings behind it. Built like the big client's window. */
public class ModuleMenu extends Screen {
    private static final int HEADER = 60, PAD = 12, RAIL = 36, TILE_W = 150, TILE_H = 54, BAR = 15, GAP = 8, ROW = 24;
    private static final String[] TABS = {"All", "Active", "HUD", "Combat", "Visual", "Utility"};
    private static int tab;

    private static final class Box {
        final float x1, y1, x2, y2;
        final Runnable action;
        Box(float x1, float y1, float x2, float y2, Runnable action) { this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2; this.action = action; }
        boolean has(float x, float y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
    }

    private final Screen parent;
    private final long opened = System.currentTimeMillis();
    private final Map<Object, Float> moving = new HashMap<Object, Float>();
    /** What can be clicked in this frame; the last one on top. */
    private final List<Box> spots = new ArrayList<Box>();
    private String search = "";
    private boolean typing;
    private Module open;
    private Option.Slider dragging;
    private float dragFrom, dragTo;
    private Option.Key capturing;
    private Option.Tint picking;
    /** 1: the square, 2: the strip with the colours. */
    private int pickDrag;
    private final float[] hsb = new float[3];
    private float scroll, wanted, content, mx, my, dt, ui, w, h, left, top, head;
    private long last;

    public ModuleMenu(Screen parent) { this.parent = parent; }

    public ModuleMenu(Screen parent, Module open) { this(parent); this.open = open; }

    @Override public void init() { Keyboard.enableRepeatEvents(true); }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
        Blossom.save();
    }

    @Override public boolean shouldPauseGame() { return false; }

    private float glide(Object key, float to) {
        Float now = moving.get(key);
        float next = now == null ? to : Draw.approach(now, to, dt, 16f);
        moving.put(key, next);
        return next;
    }

    private boolean spot(float x1, float y1, float x2, float y2, Runnable action) {
        Box box = new Box(x1, y1, x2, y2, action);
        spots.add(box);
        return box.has(mx, my);
    }

    private static void click(MinecraftClient mc) {
        mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(new net.minecraft.util.Identifier("gui.button.press"), 1f));
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        Draw.begin();
        if (client.world == null) Draw.grove(width, height, mouseX, mouseY, 0.35f);
        float in = Draw.spring((System.currentTimeMillis() - opened) / 180f);
        Draw.fill(0, 0, width, height, Math.round(0x40 * in) << 24 | 0x050506);
        Draw.fade(in);

        // One size on screen whatever GUI scale the game is set to.
        float gui = client.width / (float) width;
        ui = Math.max(client.height < 640 ? 1.5f : 2f, Math.round(client.height / 540f)) / gui;
        float room = width / ui, tall = height / ui;
        w = Math.min(room - 24 - RAIL, Math.max(270, Math.min(560, room * 0.62f))) + RAIL;
        h = Math.min(tall - 24, Math.max(170, Math.min(350, tall * 0.68f)));
        left = (width - w * ui) / 2f;
        top = (height - h * ui) / 2f + (1f - in) * 8f;
        mx = (Mouse.getX() / gui - left) / ui;
        my = ((client.height - 1 - Mouse.getY()) / gui - top) / ui;
        Draw.place(left, top, ui);
        spots.clear();

        if (dragging != null) {
            if (Mouse.isButtonDown(0)) dragging.set(dragging.min + (dragging.max - dragging.min) * Draw.clamp((mx - dragFrom) / (dragTo - dragFrom)));
            else dragging = null;
        }
        scroll = Draw.approach(scroll, wanted, dt, 20f);

        Draw.surface(0, 0, w, h, 14);
        rail();
        header();
        // A settings page has no tabs, so it starts higher.
        head = open != null ? HEADER - 13 : HEADER;
        Draw.clip(RAIL, head, w - 1, h - 1);
        int before = spots.size();
        if (open != null) settings(); else tiles();
        Draw.unclip();
        // What is scrolled out of view can't be clicked either.
        for (int i = spots.size() - 1; i >= before; i--) {
            Box b = spots.get(i);
            if (b.y2 <= head || b.y1 >= h) spots.remove(i);
        }
        float most = Math.max(0, content - (h - head));
        wanted = Math.max(0, Math.min(most, wanted));
        if (most > 0) {
            float track = h - head - 8, thumb = Math.max(18, track * (h - head) / content), y = head + 4 + (track - thumb) * Draw.clamp(scroll / most);
            Draw.pill(w - 5, y, w - 2, y + thumb, 0x33FFFFFF);
        }
        if (picking != null) picker();
        Draw.reset();
        Draw.fade(1f);
    }

    private void railButton(String icon, String name, float y, boolean here, Runnable action) {
        boolean hover = spot(7, y, 29, y + 22, action);
        if (here || hover) Draw.round(7, y, 29, y + 22, 8, here ? Draw.alpha(Draw.accent(), 0x59) : 0x14FFFFFF);
        Draw.icon(icon, 12, y + 5, 12, here ? 0xFFFFFFFF : hover ? Draw.INK : Draw.MUTED);
        if (!hover || here) return;
        float wide = Draw.width(name) + 14;
        Draw.round(-wide - 4, y + 2, -4, y + 20, 6, 0xF0101012);
        Draw.text(name, -wide + 3, y + 7.3f, Draw.INK);
    }

    private void rail() {
        Draw.fill(RAIL - 1, 1, RAIL - 0.5f, h - 1, 0x16FFFFFF);
        Draw.sign(8, 12, 20);
        railButton("box", "Modules", 46, open != Blossom.CLIENT, new Runnable() { public void run() { show(null); } });
        railButton("move", "Move HUD", h - 58, false, new Runnable() { public void run() { client.setScreen(new HudEditor(client.world == null ? parent : null)); } });
        railButton("settings", "Client", h - 32, open == Blossom.CLIENT, new Runnable() { public void run() { show(Blossom.CLIENT); } });
    }

    private void show(Module module) {
        open = module;
        picking = null;
        capturing = null;
        scroll = wanted = 0;
        typing = false;
    }

    private void header() {
        float x = RAIL + PAD;
        boolean closing = spot(w - 26, 8, w - 8, 26, new Runnable() { public void run() { close(); } });
        Draw.circle(w - 17, 17, 9, closing ? Draw.alpha(Draw.DANGER, 0x33) : 0x0DFFFFFF);
        Draw.outline(w - 26, 8, w - 8, 26, 9, closing ? 0x33FFFFFF : 0x16FFFFFF);
        Draw.icon("x", w - 21, 13, 8, closing ? Draw.DANGER : Draw.MUTED);

        if (open != null) {
            final Module module = open;
            float tx = x;
            if (module != Blossom.CLIENT) {
                boolean back = spot(x, 11, x + 18, 29, new Runnable() { public void run() { show(null); } });
                Draw.circle(x + 9, 20, 9, back ? 0x22FFFFFF : 0x0DFFFFFF);
                Draw.icon("chevron_left", x + 4, 15, 10, back ? Draw.INK : Draw.MUTED);
                tx += 25;
            }
            Draw.bold(module.name, tx, 11, 1.2f, Draw.INK);
            Draw.text(Draw.trim(module.description, (w - tx - 120) / 0.85f), tx, 25, 0.85f, Draw.MUTED);
            float right = w - 34;
            if (module != Blossom.CLIENT) {
                spot(right - 28, 10, right, 25, new Runnable() { public void run() { module.enabled ^= true; } });
                Draw.toggle(right - 28, 10, right, 25, glide(module, module.enabled ? 1f : 0f));
                right -= 34;
            }
            float wide = Draw.width("Reset") + 14;
            chip("Reset", right - wide, 10, right, 25, new Runnable() { public void run() { reset(module); } });
            Draw.fill(RAIL, HEADER - 14, w - 1, HEADER - 13.5f, 0x12FFFFFF);
            return;
        }

        int on = 0;
        for (Module m : Blossom.MODULES) if (m.enabled) on++;
        Draw.bold("Modules", x, 9, 1.2f, Draw.INK);
        Draw.text(on + " of " + Blossom.MODULES.size() + " on", x, 22.5f, 0.85f, Draw.MUTED);

        float wide = Math.max(70, Math.min(150, (w - RAIL) * 0.3f)), sx = w - 32 - wide;
        boolean over = spot(sx, 8, sx + wide, 26, new Runnable() { public void run() { typing = true; } });
        Draw.pill(sx, 8, sx + wide, 26, typing ? 0x55000000 : over ? 0x14FFFFFF : 0x0AFFFFFF);
        Draw.pillOutline(sx, 8, sx + wide, 26, typing ? Draw.accent() : Draw.alpha(Draw.accent(), over ? 0x99 : 0x59));
        Draw.icon("search", sx + 6, 13, 8, typing ? Draw.accent() : Draw.MUTED);
        String shown = search.isEmpty() && !typing ? "Search" : search + (typing && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        Draw.text(Draw.trim(shown, wide - 26), sx + 18, 13.3f, search.isEmpty() && !typing ? Draw.MUTED : Draw.INK);

        float at = x;
        for (int i = 0; i < TABS.length; i++) {
            final int mine = i;
            float tw = Draw.width(TABS[i]) + 16;
            boolean hover = spot(at, 37, at + tw, 53, new Runnable() { public void run() { tab = mine; search = ""; typing = false; scroll = wanted = 0; } });
            boolean here = tab == i && search.isEmpty();
            if (here) {
                float px = glide("tab x", at), pw = glide("tab w", tw);
                Draw.pill(px, 37, px + pw, 53, Draw.alpha(Draw.accent(), 0x4D));
                Draw.pillOutline(px, 37, px + pw, 53, Draw.accent());
            } else if (hover) Draw.pill(at, 37, at + tw, 53, 0x12FFFFFF);
            Draw.text(TABS[i], at + 8, 41.3f, here || hover ? Draw.INK : 0xFFCFC6CB);
            at += tw + 2;
        }
    }

    private void chip(String label, float x1, float y1, float x2, float y2, Runnable action) {
        boolean hover = spot(x1, y1, x2, y2, action);
        Draw.pill(x1, y1, x2, y2, hover ? 0x22FFFFFF : 0x0DFFFFFF);
        Draw.pillOutline(x1, y1, x2, y2, hover ? 0x40FFFFFF : 0x1CFFFFFF);
        Draw.centered(label, (x1 + x2) / 2f, (y1 + y2) / 2f - 3.7f, 1f, hover ? Draw.INK : 0xFFCFC6CB);
    }

    private static void reset(Module module) {
        for (Option o : module.options) o.reset();
        if (module instanceof HudModule) ((HudModule) module).home();
    }

    private List<Module> visible() {
        List<Module> out = new ArrayList<Module>();
        String wantedText = search.trim().toLowerCase(Locale.ROOT);
        for (Module m : Blossom.MODULES) {
            boolean in;
            if (!wantedText.isEmpty()) in = (m.name + " " + m.description).toLowerCase(Locale.ROOT).contains(wantedText);
            else in = tab == 0 || (tab == 1 ? m.enabled : m.category.ordinal() == tab - 2);
            if (in) out.add(m);
        }
        return out;
    }

    private void tiles() {
        List<Module> modules = visible();
        float inner = w - RAIL - 2 * PAD - 6;
        int columns = Math.max(2, (int) ((inner + GAP) / (TILE_W + GAP)));
        float tw = (inner - (columns - 1) * GAP) / columns, start = HEADER + 4 - scroll;
        if (modules.isEmpty()) Draw.text(tab == 1 && search.isEmpty() ? "Nothing is on yet." : "No modules found.", RAIL + PAD + 4, start + 4, Draw.MUTED);
        for (int i = 0; i < modules.size(); i++) tile(modules.get(i), RAIL + PAD + i % columns * (tw + GAP), start + i / columns * (TILE_H + GAP), tw);
        content = 4 + PAD + (modules.size() + columns - 1) / columns * (TILE_H + GAP);
    }

    private void tile(final Module m, float x, float y, float tw) {
        if (y + TILE_H < HEADER || y > h) return;
        boolean inside = my > HEADER && my < h;
        boolean over = spot(x, y, x + tw, y + TILE_H - BAR, new Runnable() { public void run() { if (m.options.isEmpty()) m.enabled ^= true; else show(m); } }) && inside;
        boolean bar = spot(x, y + TILE_H - BAR, x + tw, y + TILE_H, new Runnable() { public void run() { m.enabled ^= true; } }) && inside;
        float hover = glide(m.name, over || bar ? 1f : 0f), on = glide(m, m.enabled ? 1f : 0f);
        int accent = Draw.accent(), color = Draw.blend(Draw.OFF, Draw.ON, on);
        Draw.part(x, y, x + tw, y + TILE_H - BAR, 8, true, Draw.blend(0x59000000, Draw.alpha(accent, 0x30), hover));
        Draw.part(x, y + TILE_H - BAR, x + tw, y + TILE_H, 8, false, bar ? Draw.blend(color, 0xFFFFFFFF, 0.14f) : color);
        Draw.outline(x, y, x + tw, y + TILE_H, 8, Draw.blend(Draw.blend(0x26FFFFFF, Draw.alpha(accent, 0x80), on), Draw.blend(accent, 0xFFFFFFFF, 0.5f), hover));
        Draw.round(x + 7, y + 8, x + 31, y + 32, 7, Draw.blend(0xFF29262A, Draw.tone(accent, 0.62f), on));
        Draw.icon(m.icon, x + 11, y + 12, 16, Draw.blend(Draw.MUTED, 0xFFFFFFFF, Math.max(on, hover * 0.7f)));
        Draw.text(Draw.trim(m.name, tw - 43), x + 37, y + 10.5f, Draw.INK);
        Draw.text(Draw.trim(m.category.shown(), (tw - 60) / 0.85f), x + 37, y + 22.5f, 0.85f, Draw.MUTED);
        if (!m.options.isEmpty()) Draw.icon("settings", x + tw - 15, y + 21, 8, Draw.alpha(over ? Draw.INK : Draw.MUTED, 0x60 + Math.round(0x9F * hover)));
        Draw.centered(m.enabled ? "ON" : "OFF", x + tw / 2f, y + TILE_H - BAR + 3.8f, 1f, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------ one module's settings

    private void settings() {
        float x = RAIL + PAD, wide = w - RAIL - 2 * PAD - 6, y = head + 7 - scroll;
        float tall = open.options.size() * ROW;
        Draw.round(x, y, x + wide, y + tall, 10, 0x0EFFFFFF);
        Draw.outline(x, y, x + wide, y + tall, 10, 0x12FFFFFF);
        for (int i = 0; i < open.options.size(); i++) row(open.options.get(i), x, y + i * ROW, wide, i > 0);
        content = tall + 7 + PAD;
    }

    private void row(final Option option, float x, float y, float wide, boolean line) {
        if (line) Draw.fill(x + 10, y, x + wide - 10, y + 0.5f, 0x12FFFFFF);
        float cw = Math.min(130, wide / 2 - 4), x2 = x + wide - 8, x1 = x2 - cw;
        Draw.text(Draw.trim(option.name, wide - cw - 20), x + 9, y + 8.3f, Draw.INK);
        final int accent = Draw.accent();
        if (option instanceof Option.Toggle) {
            final Option.Toggle o = (Option.Toggle) option;
            spot(x, y, x + wide, y + ROW, new Runnable() { public void run() { o.on ^= true; } });
            Draw.toggle(x2 - 26, y + 5, x2, y + ROW - 5, glide(o, o.on ? 1f : 0f));
        } else if (option instanceof Option.Slider) {
            final Option.Slider o = (Option.Slider) option;
            String value = o.shown();
            float vw = Math.max(32, Draw.width(value) + 10);
            final float from = x1, to = x2 - vw - 7;
            boolean hover = spot(from - 5, y + 3, to + 5, y + ROW - 3, new Runnable() { public void run() { dragging = o; dragFrom = from; dragTo = to; } }) || dragging == o;
            float fill = from + (to - from) * Draw.clamp((o.value - o.min) / (o.max - o.min)), cy = y + ROW / 2f;
            Draw.pill(from, cy - 2, to, cy + 2, 0x1FFFFFFF);
            if (fill > from + 3) Draw.pill(from, cy - 2, fill, cy + 2, accent);
            Draw.circle(fill, cy + 0.7f, hover ? 5.3f : 4.3f, 0x55000000);
            Draw.circle(fill, cy, hover ? 5 : 4, 0xFFFFFFFF);
            Draw.pill(x2 - vw, y + 4.5f, x2, y + ROW - 4.5f, 0x0DFFFFFF);
            Draw.pillOutline(x2 - vw, y + 4.5f, x2, y + ROW - 4.5f, 0x14FFFFFF);
            Draw.centered(value, x2 - vw / 2f, y + 8.3f, 1f, Draw.INK);
        } else if (option instanceof Option.Choice) {
            final Option.Choice o = (Option.Choice) option;
            final float middle = (x1 + x2) / 2f;
            boolean hover = spot(x1, y + 4, x2, y + ROW - 4, new Runnable() { public void run() { o.turn(mx < middle ? -1 : 1); } });
            Draw.pill(x1, y + 4, x2, y + ROW - 4, hover ? 0x16FFFFFF : 0x0AFFFFFF);
            Draw.pillOutline(x1, y + 4, x2, y + ROW - 4, hover ? 0x2AFFFFFF : 0x14FFFFFF);
            Draw.icon("chevron_left", x1 + 4, y + 8, 8, accent);
            Draw.icon("chevron_right", x2 - 12, y + 8, 8, accent);
            Draw.centered(Draw.trim(o.value(), cw - 28), middle, y + 8.3f, 1f, Draw.INK);
        } else if (option instanceof Option.Tint) {
            final Option.Tint o = (Option.Tint) option;
            boolean hover = spot(x2 - 20, y + 4, x2, y + ROW - 4, new Runnable() { public void run() {
                picking = picking == o ? null : o;
                Color.RGBtoHSB(o.value >> 16 & 255, o.value >> 8 & 255, o.value & 255, hsb);
            } });
            Draw.round(x2 - 20, y + 5, x2, y + ROW - 5, 5, 0xFF000000 | o.value);
            Draw.outline(x2 - 20, y + 5, x2, y + ROW - 5, 5, hover || picking == o ? 0xFFFFFFFF : 0x66FFFFFF);
            int count = Math.min(Option.Tint.PALETTE.length, (int) ((cw - 23) / 12));
            for (int i = 0; i < count; i++) {
                final int color = Option.Tint.PALETTE[i];
                float bx = x2 - 26 - (count - i) * 12 + 3;
                boolean over = spot(bx - 1, y + 5, bx + 10, y + ROW - 5, new Runnable() { public void run() { o.value = color; picking = null; } });
                Draw.round(bx, y + 7.5f, bx + 9, y + 16.5f, 3, 0xFF000000 | color);
                if (o.value == color || over) Draw.outline(bx - 1.5f, y + 6, bx + 10.5f, y + 18, 4, o.value == color ? 0xFFFFFFFF : 0x66FFFFFF);
            }
        } else if (option instanceof Option.Key) {
            final Option.Key o = (Option.Key) option;
            boolean now = capturing == o;
            String value = now ? "Press a key" : o.shown();
            float vw = Draw.width(value) + 16;
            boolean hover = spot(x2 - vw, y + 4, x2, y + ROW - 4, new Runnable() { public void run() { capturing = o; } });
            Draw.pill(x2 - vw, y + 4, x2, y + ROW - 4, now ? Draw.alpha(accent, 0x33) : hover ? 0x18FFFFFF : 0x0DFFFFFF);
            Draw.pillOutline(x2 - vw, y + 4, x2, y + ROW - 4, now ? accent : 0x1CFFFFFF);
            Draw.centered(value, x2 - vw / 2f, y + 8.3f, 1f, Draw.INK);
        }
    }

    /** Any colour: brightness and strength in a square, the colours on a strip below. */
    private void picker() {
        final float pw = 120, ph = 96, x = w - pw - 26, y = Math.max(HEADER, Math.min(h - ph - 8, HEADER + 20)), sx = x + 8, sy = y + 8, sw = pw - 16, sh = 62, hy = sy + sh + 7;
        spot(x, y, x + pw, y + ph, new Runnable() { public void run() { } });
        spot(sx, sy, sx + sw, sy + sh, new Runnable() { public void run() { pickDrag = 1; } });
        spot(sx, hy, sx + sw, hy + 9, new Runnable() { public void run() { pickDrag = 2; } });
        if (!Mouse.isButtonDown(0)) pickDrag = 0;
        if (pickDrag == 1) { hsb[1] = Draw.clamp((mx - sx) / sw); hsb[2] = 1f - Draw.clamp((my - sy) / sh); }
        if (pickDrag == 2) hsb[0] = Math.min(0.999f, Draw.clamp((mx - sx) / sw));
        if (pickDrag != 0) picking.value = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
        Draw.round(x, y, x + pw, y + ph, 10, 0xFA121114);
        Draw.outline(x, y, x + pw, y + ph, 10, 0x30FFFFFF);
        Draw.sideways(sx, sy, sx + sw, sy + sh, 0xFFFFFFFF, Color.HSBtoRGB(hsb[0], 1f, 1f));
        Draw.gradient(sx, sy, sx + sw, sy + sh, 0x00000000, 0xFF000000);
        for (int i = 0; i < 6; i++) Draw.sideways(sx + sw * i / 6f, hy, sx + sw * (i + 1) / 6f, hy + 9, Color.HSBtoRGB(i / 6f, 1f, 1f), Color.HSBtoRGB((i + 1) / 6f, 1f, 1f));
        float cx = sx + sw * hsb[1], cy = sy + sh * (1f - hsb[2]), hx = sx + sw * hsb[0];
        Draw.circle(cx, cy, 4, 0xFFFFFFFF);
        Draw.circle(cx, cy, 2.8f, 0xFF000000 | picking.value);
        Draw.round(hx - 2, hy - 1.5f, hx + 2, hy + 10.5f, 2, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------ mouse and keys

    private void close() {
        client.setScreen(parent);
        if (parent == null && client.world != null) client.closeScreen();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        typing = false;
        capturing = null;
        if (button == 1 && open != null && open != Blossom.CLIENT) { show(null); return; }
        for (int i = spots.size() - 1; i >= 0; i--) {
            Box b = spots.get(i);
            if (!b.has(mx, my)) continue;
            if (button != 0) return;
            click(client);
            b.action.run();
            return;
        }
        picking = null;
        if (button == 0 && (mx < 0 || my < 0 || mx > w || my > h)) close();
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && picking == null) wanted -= Math.signum(wheel) * 36;
    }

    @Override
    protected void keyPressed(char typed, int code) {
        if (capturing != null) {
            capturing.code = code == Keyboard.KEY_ESCAPE ? 0 : code;
            // Without a key the menu could never be opened again.
            if (capturing == Blossom.CLIENT.menuKey && capturing.code == 0) capturing.reset();
            capturing = null;
            return;
        }
        if (code == Keyboard.KEY_ESCAPE) {
            if (picking != null) picking = null;
            else if (!search.isEmpty()) { search = ""; typing = false; }
            else if (open != null) show(null);
            else close();
        } else if (Blossom.closes(code)) close();
        else if (open == null) {
            // Typing searches, without a click first.
            if (code == Keyboard.KEY_BACK) { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); }
            else if (typed >= ' ' && typed != 127 && search.length() < 30) { search += typed; typing = true; }
            else return;
            scroll = wanted = 0;
        }
    }

    /** For the test: as if typed. */
    public void type(String words) { search = words; typing = true; }

    public void pick(Option.Tint tint) { picking = tint; Color.RGBtoHSB(tint.value >> 16 & 255, tint.value >> 8 & 255, tint.value & 255, hsb); }
}
