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
        Component label;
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
    /** Entries come up from below instead of in from the left: for a menu in the middle. */
    boolean rises;
    private long openedAt, leftAt;
    private Runnable next;
    private long lastFrame;
    private final AccountMenu accounts = new AccountMenu();

    MenuScreen(Component title) {
        super(title);
    }

    /** To be called first in init(): an empty menu that comes in from the start. */
    void opened() {
        openedAt = System.currentTimeMillis();
        leftAt = 0;
        next = null;
        entries.clear();
    }

    /** How far the menu has come in, 0 to 1, over {@code ms}; back to 0 while it leaves. */
    float appear(long delay, float ms) {
        long now = System.currentTimeMillis();
        float in = Math.max(0f, Math.min(1f, GuiRender.spring((now - openedAt - delay) / ms)));
        return leftAt == 0 ? in : in * Math.max(0f, 1f - (now - leftAt) / 110f);
    }

    /** Runs what a button does. In the main menu the entries leave first; in a world nothing may wait. */
    void go(Runnable action) {
        if (minecraft.level != null) { action.run(); return; }
        if (next != null) return;
        next = action;
        leftAt = System.currentTimeMillis();
    }

    @Override
    public void tick() {
        super.tick();
        if (next == null || System.currentTimeMillis() - leftAt < 100) return;
        Runnable action = next;
        next = null;
        action.run();
    }

    /** Who is signed in, with the other accounts behind a click. */
    int drawAccount(GuiGraphics ctx, int x, int y, int mouseX, int mouseY, int accent, float appear) {
        return accounts.draw(ctx, x, y, mouseX, mouseY, accent, appear);
    }

    void add(String icon, Component label, Kind kind, Runnable action) {
        label = GuiRender.clean(label);
        entries.add(new Entry(icon, label, kind, action));
    }

    /** Mod Menu's list of mods, when it is installed: its own buttons sit in vanilla's menus, which these stand in for. */
    void addModMenu() {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("modmenu")) return;
        add("layers", dev.crystal.client.util.Lang.literal("Mods"), Kind.TILE, () -> {
            try {
                minecraft.setScreen((Screen) Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                        .getMethod("createModsScreen", Screen.class).invoke(null, this));
            } catch (ReflectiveOperationException e) {
                CrystalClient.LOGGER.warn("[Blossom] Mod Menu did not open", e);
            }
        });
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
            float appear = appear(40L * i, 420f);
            ctx.pose().pushMatrix();
            ctx.pose().translate(rises ? 0f : (appear - 1f) * 16f, rises ? (1f - appear) * 10f : 0f);
            draw(ctx, e, appear, accent);
            ctx.pose().popMatrix();
        }
    }

    private static void draw(GuiGraphics ctx, Entry e, float appear, int accent) {
        boolean first = e.kind == Kind.FIRST, leave = e.kind == Kind.LEAVE;
        int tint = leave ? PanelScreen.COL_DANGER : accent;
        int fill = first ? GuiRender.blend(accent, 0xFFFFFFFF, 0.16f * e.hover)
                : GuiRender.blend(GuiRender.tone(tint, leave ? 0.03f : 0.09f), GuiRender.tone(tint, 0.24f), e.hover);
        int text = first ? GuiRender.onAccent(accent) : leave ? GuiRender.blend(0xFFE58A86, 0xFFFFC2BF, e.hover) : GuiRender.INK;
        int icon = first ? text : leave ? text : GuiRender.blend(accent, 0xFFFFFFFF, 0.35f * e.hover);
        int a = Math.round(255 * appear), x2 = e.x + e.w, y2 = e.y + e.h;

        // Everything leans like the logo; the edge in the accent grows under the pointer.
        float edge = first ? 0f : 1.5f + 2.5f * e.hover;
        GuiRender.leaning(ctx, e.x + edge, e.y, x2, y2, GuiRender.withAlpha(fill, Math.round(a * (first ? 1f : 0.86f))));
        if (!first) GuiRender.leaning(ctx, e.x, e.y, e.x + edge, y2, GuiRender.withAlpha(tint, a));

        int size = 10, room = e.w - 40;
        String label = GuiRender.trimToWidth(e.label.getString().replace("...", "").replace("…", ""), room);
        int cy = e.y + e.h / 2;
        GuiRender.icon(ctx, e.icon, e.x + 13, cy - size / 2, size, GuiRender.withAlpha(icon, a));
        GuiRender.text(ctx, label, e.x + 30, cy - 4, GuiRender.withAlpha(text, a));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (accounts.click(click.x(), click.y())) return true;
            for (Entry e : entries) {
                if (!e.contains(click.x(), click.y())) continue;
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
                go(e.action);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    static int accent() {
        return CrystalClient.getInstance().getThemeManager().getAccent();
    }
}
