package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.misc.CrystalMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Any colour for a setting: a field for strength and brightness, a bar for the hue, the hex code, and the last ones used. Shown live. */
public class ColorPickScreen extends Screen {

    private static final int W = 196, FIELD_W = 148, FIELD_H = 96, H = 206;
    /** The last colours chosen, newest first. */
    private static final List<Integer> RECENT = new ArrayList<>();

    private final Screen back;
    private final ColorSetting setting;
    private final int before;
    private final int accent = CrystalClient.getInstance().getThemeManager().getAccent();
    private float hue, strength, value;
    /** 1 the field, 2 the hue bar, 0 nothing. */
    private int held;
    /** What is being typed after the #, or null. */
    private StringBuilder typed;

    public ColorPickScreen(Screen back, ColorSetting setting) {
        super(dev.crystal.client.util.Lang.literal("Farbe wählen"));
        this.back = back;
        this.setting = setting;
        this.before = setting.getValue();
        take(before);
    }

    @Override public boolean isPauseScreen() { return false; }

    /** The game stays clear behind it, to see the colour at work. */
    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) super.renderBackground(ctx, mouseX, mouseY, delta);
    }

    private void take(int rgb) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float most = Math.max(r, Math.max(g, b)), span = most - Math.min(r, Math.min(g, b));
        value = most;
        strength = most == 0f ? 0f : span / most;
        // A grey has no hue of its own: the bar stays where it was.
        if (span > 0f) hue = Mth.positiveModulo((most == r ? (g - b) / span : most == g ? 2f + (b - r) / span : 4f + (r - g) / span) / 6f, 1f);
    }

    private static int rgb(float h, float s, float v) { return 0xFF000000 | Mth.hsvToRgb(Math.min(h, 0.9999f), s, v); }

    private void show() { setting.setValue(rgb(hue, strength, value)); }

    private float scale() { return CrystalMenu.uiScale(); }
    private int left() { return Math.round((width / scale() - W) / 2f); }
    private int top() { return Math.round((height / scale() - H) / 2f); }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        float scale = scale();
        double mx = mouseX / scale, my = mouseY / scale;
        ctx.pose().pushMatrix();
        ctx.pose().scale(scale, scale);
        int x = left(), y = top(), now = 0xFF000000 | setting.getValue();
        PanelScreen.surface(ctx, x, y, x + W, y + H, 12, accent);
        GuiRender.roundedRect(ctx, x, y, x + W, y + H, 12, 0x80080809);
        GuiRender.heading(ctx, "Farbe wählen", x + 12, y + 9, 1.1f, GuiRender.INK);
        GuiRender.scaledText(ctx, German.of(setting.getName()), x + 12, y + 21, 0.8f, GuiRender.ASH);
        // The old colour beside the new one.
        GuiRender.roundedRect(ctx, x + W - 52, y + 9, x + W - 12, y + 25, 6, now);
        ctx.fill(x + W - 30, y + 9, x + W - 18, y + 25, 0xFF000000 | before);
        GuiRender.roundedRect(ctx, x + W - 24, y + 9, x + W - 12, y + 25, 6, 0xFF000000 | before);
        GuiRender.roundedOutline(ctx, x + W - 52, y + 9, x + W - 12, y + 25, 6, 0x4DFFFFFF);

        int fx = x + 12, fy = y + 32;
        for (int i = 0; i < FIELD_W; i += 2) ctx.fillGradient(fx + i, fy, fx + i + 2, fy + FIELD_H, rgb(hue, i / (FIELD_W - 2f), 1f), 0xFF000000);
        int kx = fx + Math.round(strength * FIELD_W), ky = fy + Math.round((1f - value) * FIELD_H);
        GuiRender.circle(ctx, kx, ky, 5, 0xFF000000);
        GuiRender.circle(ctx, kx, ky, 4, 0xFFFFFFFF);
        GuiRender.circle(ctx, kx, ky, 3, now);

        int hx = fx + FIELD_W + 10;
        for (int i = 0; i < 6; i++) ctx.fillGradient(hx, fy + i * FIELD_H / 6, hx + 14, fy + (i + 1) * FIELD_H / 6, rgb(i / 6f, 1f, 1f), rgb((i + 1) / 6f, 1f, 1f));
        int hy = fy + Math.round(hue * FIELD_H);
        GuiRender.roundedRect(ctx, hx - 3, hy - 3, hx + 17, hy + 3, 3, 0xFF000000);
        GuiRender.roundedRect(ctx, hx - 2, hy - 2, hx + 16, hy + 2, 2, 0xFFFFFFFF);

        int[] palette = ColorSetting.PALETTE;
        for (int i = 0; i < palette.length; i++) dot(ctx, palette[i], fx + 6 + i * 14, fy + FIELD_H + 13, mx, my);
        for (int i = 0; i < RECENT.size(); i++) dot(ctx, RECENT.get(i), fx + 6 + i * 14, fy + FIELD_H + 28, mx, my);
        if (RECENT.isEmpty()) GuiRender.scaledText(ctx, "Hier stehen deine letzten Farben", fx, fy + FIELD_H + 25, 0.8f, GuiRender.ASH);

        int by = y + H - 26;
        String hex = "#" + (typed != null ? typed + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "") : String.format("%06X", now & 0xFFFFFF));
        GuiRender.roundedRect(ctx, fx, by, fx + 62, by + 16, 6, 0x59000000);
        GuiRender.roundedOutline(ctx, fx, by, fx + 62, by + 16, 6, typed != null ? accent : 0x2EFFFFFF);
        GuiRender.text(ctx, net.minecraft.network.chat.Component.literal(hex), fx + 6, by + 4, GuiRender.INK);
        button(ctx, "Zurück", x + W - 114, by, 48, false, mx, my);
        button(ctx, "Fertig", x + W - 62, by, 50, true, mx, my);
        ctx.pose().popMatrix();
    }

    private void dot(GuiGraphics ctx, int color, int cx, int cy, double mx, double my) {
        boolean on = (color & 0xFFFFFF) == (setting.getValue() & 0xFFFFFF), hover = Math.abs(mx - cx) < 7 && Math.abs(my - cy) < 7;
        if (on || hover) GuiRender.circle(ctx, cx, cy, 6, on ? 0xFFFFFFFF : 0x66FFFFFF);
        GuiRender.circle(ctx, cx, cy, 5, 0xFF000000 | color);
        if ((color & 0xFFFFFF) == 0) GuiRender.roundedOutline(ctx, cx - 5, cy - 5, cx + 5, cy + 5, 5, 0x4DFFFFFF);
    }

    private void button(GuiGraphics ctx, String label, int x, int y, int w, boolean main, double mx, double my) {
        PanelScreen.Box box = new PanelScreen.Box(x, y, x + w, y + 16);
        PanelScreen.chip(ctx, box, label, main, box.contains(mx, my), accent);
    }

    private void drag(double mx, double my) {
        int fx = left() + 12, fy = top() + 32;
        float down = (float) Mth.clamp((my - fy) / FIELD_H, 0, 1);
        if (held == 1) {
            strength = (float) Mth.clamp((mx - fx) / FIELD_W, 0, 1);
            value = 1f - down;
        } else hue = down;
        show();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x() / scale(), my = click.y() / scale();
        int x = left(), y = top(), fx = x + 12, fy = y + 32, by = y + H - 26;
        typed = null;
        if (mx < x || mx > x + W || my < y || my > y + H) { onClose(); return true; }
        if (my >= fy - 2 && my <= fy + FIELD_H + 2) {
            held = mx >= fx - 3 && mx <= fx + FIELD_W + 3 ? 1 : mx > fx + FIELD_W + 3 ? 2 : 0;
            if (held != 0) drag(mx, my);
            return true;
        }
        int i = (int) Math.floor((mx - fx + 1) / 14);
        if (Math.abs(my - fy - FIELD_H - 13) < 7 && i >= 0 && i < ColorSetting.PALETTE.length) set(ColorSetting.PALETTE[i]);
        else if (Math.abs(my - fy - FIELD_H - 28) < 7 && i >= 0 && i < RECENT.size()) set(RECENT.get(i));
        else if (my >= by && my <= by + 16) {
            if (mx < fx + 62) typed = new StringBuilder();
            else if (mx >= x + W - 62) onClose();
            else if (mx >= x + W - 114 && mx < x + W - 66) set(before);
        }
        return true;
    }

    private void set(int color) {
        setting.setValue(0xFF000000 | color);
        take(color);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        if (held != 0) drag(click.x() / scale(), click.y() / scale());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        held = 0;
        return true;
    }

    private void type(String text) {
        for (char c : text.toCharArray()) {
            if (Character.digit(c, 16) < 0 || c > 'f') continue;
            if (typed == null || typed.length() >= 6) typed = new StringBuilder();
            typed.append(Character.toUpperCase(c));
        }
        if (typed != null && typed.length() == 6) {
            set(Integer.parseInt(typed.toString(), 16));
            typed = null;
        }
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        type(String.valueOf((char) input.codepoint()));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (typed == null) typed = new StringBuilder(String.format("%06X", setting.getValue() & 0xFFFFFF));
            if (typed.length() > 0) typed.deleteCharAt(typed.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_V && input.hasControlDownWithQuirk()) {
            typed = null;
            type(minecraft.keyboardHandler.getClipboard().trim());
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { onClose(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        Integer now = 0xFF000000 | setting.getValue();
        if (now != (0xFF000000 | before)) {
            RECENT.remove(now);
            RECENT.add(0, now);
            if (RECENT.size() > 12) RECENT.remove(12);
        }
        CrystalClient.getInstance().getConfigManager().save();
        minecraft.setScreen(back);
    }
}
