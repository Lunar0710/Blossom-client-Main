package dev.blossom.legacy.gui;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import dev.blossom.legacy.HudModule;
import dev.blossom.legacy.Module;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Mouse;

/** Drag what is on the screen to where it should be, or its corner to make it larger. */
public class HudEditor extends Screen {
    private static final float NEAR = 4f;
    private final Screen parent;
    private HudModule held;
    private boolean resizing;
    private float grabX, grabY, startSize, startW, mx, my, lineX = -1, lineY = -1;

    public HudEditor(Screen parent) { this.parent = parent; }

    private HudModule under(float x, float y) {
        HudModule found = null;
        for (Module m : Blossom.MODULES) {
            if (!m.enabled || !(m instanceof HudModule)) continue;
            HudModule h = (HudModule) m;
            float hx = h.x(width), hy = h.y(height);
            if (x >= hx - 2 && x < hx + h.w() + 3 && y >= hy - 2 && y < hy + h.h() + 3) found = h;
        }
        return found;
    }

    private boolean corner(HudModule h) { return Math.abs(mx - h.x(width) - h.w()) < 5 && Math.abs(my - h.y(height) - h.h()) < 5; }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw.begin();
        float gui = client.width / (float) width;
        mx = Mouse.getX() / gui;
        my = (client.height - 1 - Mouse.getY()) / gui;
        if (client.world == null) Draw.grove(width, height, mx, my, 0.35f);
        else Draw.fill(0, 0, width, height, 0x50000000);
        if (held != null && !Mouse.isButtonDown(0)) held = null;
        lineX = lineY = -1;
        if (held != null && resizing) {
            float x = held.x(width), y = held.y(height);
            held.size.set(startSize * Math.max(0.1f, (mx - x) / startW));
            held.moveTo(x, y, width, height);
        } else if (held != null) {
            held.moveTo(snap(mx - grabX, held.w(), width, true), snap(my - grabY, held.h(), height, false), width, height);
        }
        if (lineX >= 0) Draw.fill(lineX - 0.25f, 0, lineX + 0.25f, height, Draw.accent());
        if (lineY >= 0) Draw.fill(0, lineY - 0.25f, width, lineY + 0.25f, Draw.accent());
        Blossom.drawHud(client, width, height, true);

        HudModule marked = held != null ? held : under(mx, my);
        for (Module m : Blossom.MODULES) {
            if (!m.enabled || !(m instanceof HudModule)) continue;
            HudModule h = (HudModule) m;
            float x = h.x(width), y = h.y(height), x2 = x + h.w(), y2 = y + h.h();
            Draw.outline(x - 1, y - 1, x2 + 1, y2 + 1, 4, h == marked ? 1f : 0.5f, h == marked ? Draw.accent() : 0x30FFFFFF);
            if (h != marked) continue;
            Draw.circle(x2, y2, resizing && held == h || corner(h) ? 3.5f : 2.5f, 0xFFFFFFFF);
            String name = h.name + (resizing && held == h ? "  " + h.size.shown() : "");
            float w = Draw.width(name) + 10, nx = Math.max(2, Math.min(width - w - 2, (x + x2 - w) / 2f)), ny = y > 18 ? y - 16 : y2 + 4;
            Draw.pill(nx, ny, nx + w, ny + 13, 0xE6101012);
            Draw.text(name, nx + 5, ny + 2.8f, Draw.INK);
        }
        if (held == null) {
            String hint = "Drag to move  \u00b7  dot to resize  \u00b7  right click: settings";
            float w = Draw.width(hint) + 20;
            Draw.pill((width - w) / 2f, height * 0.3f - 9, (width + w) / 2f, height * 0.3f + 9, 0xC4080809);
            Draw.pillOutline((width - w) / 2f, height * 0.3f - 9, (width + w) / 2f, height * 0.3f + 9, 0x24FFFFFF);
            Draw.centered(hint, width / 2f, height * 0.3f - 3.7f, 1f, Draw.INK);
        }
    }

    /** Sticks to the middle of the screen, and to the edges and middles of the others. */
    private float snap(float at, float size, int room, boolean across) {
        float best = NEAR, to = at, line = -1;
        float[] mine = {0, size / 2f, size};
        java.util.List<Float> lines = new java.util.ArrayList<Float>();
        lines.add(room / 2f);
        for (Module m : Blossom.MODULES) {
            if (!m.enabled || m == held || !(m instanceof HudModule)) continue;
            HudModule h = (HudModule) m;
            float a = across ? h.x(width) : h.y(height), s = across ? h.w() : h.h();
            lines.add(a);
            lines.add(a + s);
        }
        for (float l : lines) for (float part : mine) {
            float off = Math.abs(at + part - l);
            if (off < best) { best = off; to = l - part; line = l; }
        }
        if (across) lineX = line; else lineY = line;
        return to;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        HudModule hit = under(mx, my);
        if (hit == null) return;
        if (button == 1) { client.setScreen(new ModuleMenu(parent, hit)); return; }
        if (button != 0) return;
        held = hit;
        resizing = corner(hit);
        grabX = mx - hit.x(width);
        grabY = my - hit.y(height);
        startSize = hit.size.value;
        startW = Math.max(1f, hit.w());
    }

    @Override
    protected void keyPressed(char typed, int code) {
        if (!Blossom.closes(code)) return;
        client.setScreen(parent);
        if (parent == null) client.closeScreen();
    }

    @Override public void removed() { Blossom.save(); }

    @Override public boolean shouldPauseGame() { return false; }
}
