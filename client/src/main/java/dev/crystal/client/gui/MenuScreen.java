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
            draw(ctx, e, appear, accent, i % 2 == 0);
            ctx.pose().popMatrix();
        }
    }

    private static void draw(GuiGraphics ctx, Entry e, float appear, int accent, boolean low) {
        boolean first = e.kind == Kind.FIRST, leave = e.kind == Kind.LEAVE;
        int tint = leave ? PanelScreen.COL_DANGER : accent;
        int left = first ? GuiRender.blend(accent, 0xFFFFFFFF, 0.1f * e.hover) : GuiRender.blend(0xFF110C0F, tint, 0.06f + 0.2f * e.hover);
        int right = first ? GuiRender.blend(accent, 0xFFFFFFFF, 0.34f + 0.12f * e.hover) : GuiRender.blend(0xFF110C0F, tint, 0.17f + 0.43f * e.hover);
        int text = first ? GuiRender.onAccent(accent) : leave ? GuiRender.blend(0xFFE58A86, 0xFFFFC2BF, e.hover) : GuiRender.INK;
        int icon = first ? text : leave ? text : GuiRender.blend(accent, 0xFFFFFFFF, 0.35f * e.hover);
        int a = Math.round(255 * appear), x2 = e.x + e.w, y2 = e.y + e.h;

        int solid = Math.round(a * (first ? 1f : 0.93f)), r = Math.round(e.h / 6f);
        if (!first) GuiRender.roundedOutline(ctx, e.x - 1, e.y - 1, x2 + 1, y2 + 1, r + 1, GuiRender.withAlpha(tint, Math.round(a * 0.35f * e.hover)));
        GuiRender.sideways(ctx, e.x, e.y, x2, y2, r, GuiRender.withAlpha(left, solid), GuiRender.withAlpha(right, solid));
        if (!first) GuiRender.roundedOutline(ctx, e.x, e.y, x2, y2, r, GuiRender.withAlpha(tint, Math.round(a * (0.2f + 0.75f * e.hover))));
        ctx.fill(e.x + r, e.y, x2 - r, e.y + 1, GuiRender.withAlpha(0xFFFFFFFF, Math.round(a * (first ? 0.45f : 0.16f + 0.14f * e.hover))));

        // A word a little too long for its tile gets smaller before it is cut ("Open to LAN").
        int size = 10, room = e.w - 36;
        String label = e.label.getString().replace("...", "").replace("…", "");
        float small = Math.max(0.75f, Math.min(1f, room / (float) Math.max(1, GuiRender.width(label))));
        label = GuiRender.trimToWidth(label, (int) Math.ceil(room / small));
        int cy = e.y + e.h / 2;
        GuiRender.icon(ctx, e.icon, e.x + 13, cy - size / 2, size, GuiRender.withAlpha(icon, a));
        ctx.pose().pushMatrix();
        ctx.pose().translate(e.x + 30, cy - 4 * small);
        ctx.pose().scale(small, small);
        GuiRender.text(ctx, label, 0, 0, GuiRender.withAlpha(text, a));
        ctx.pose().popMatrix();
        // A petal never lies on the words.
        bloom(ctx, e, tint, a, low, e.x + 30 + GuiRender.width(label) * small < x2 - 19);
    }

    /** Loose petals at the right end of an entry; under the pointer a blossom opens in the corner, the first entry always has one. */
    private static void bloom(GuiGraphics ctx, Entry e, int tint, int a, boolean low, boolean loose) {
        boolean first = e.kind == Kind.FIRST;
        float k = e.h / 28f, x2 = e.x + e.w, open = first ? 1f : e.hover;
        // Every entry sways a little out of step with the others.
        float sway = (float) Math.sin(System.currentTimeMillis() % 6283185L / 1000.0 + e.y * 0.05 + e.x);
        int petal = first ? GuiRender.flowerOn(tint, GuiRender.blend(tint, 0xFFFFFFFF, 0.75f)) : GuiRender.blend(tint, 0xFFFFFFFF, 0.35f);
        float shown = first ? 0.95f : 0.8f * (1f - e.hover);
        if (loose) GuiRender.flower(ctx, false, x2 - (first ? 33f : 13f) * k, e.y + (first || low ? 18f : 11f) * k + sway * 0.5f, 10f * k,
                (low ? -0.65f : 0.45f) + sway * 0.12f, GuiRender.withAlpha(petal, Math.round(a * shown)));
        if (e.w > 130) GuiRender.flower(ctx, false, x2 - (first ? 47f : 26f) * k, e.y + (first || low ? 9f : 19f) * k - sway * 0.5f, 6.5f * k,
                (low ? 1.2f : -1.4f) - sway * 0.15f, GuiRender.withAlpha(petal, Math.round(a * shown * 0.65f)));
        if (open < 0.02f) return;
        float size = (first ? 29f + 2f * e.hover : 25f * open) * k, angle = 0.3f + sway * 0.05f + (first ? 0.35f * e.hover : -1.6f * (1f - open));
        float cx = x2 - 9f * k, cy = e.y + 6.5f * k;
        GuiRender.flower(ctx, true, cx + 0.5f, cy + 1.2f, size * 1.04f, angle, GuiRender.withAlpha(0xFF000000, Math.round(a * 0.3f * open)));
        GuiRender.flower(ctx, true, cx, cy, size, angle, GuiRender.withAlpha(first ? GuiRender.flowerOn(tint, GuiRender.blend(tint, 0xFFFFFFFF, 0.72f)) : GuiRender.blend(tint, 0xFFFFFFFF, 0.5f), Math.round(a * open)));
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
