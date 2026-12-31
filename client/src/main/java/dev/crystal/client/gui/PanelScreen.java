package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.misc.CrystalMenu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/**
 * The window the module menu and the Cosmetics menu share: its size and place,
 * the strip on the left that leads from one to the other, the header with
 * title, search, close and tabs, and the small icons.
 */
public abstract class PanelScreen extends Screen {

    static final int HEADER_H = 60, PAD = 12, RAIL = 36;
    static final int COL_DANGER = 0xFFD9605A, COL_ON = 0xFF1FC95B, COL_OFF = 0xFFE5333F, COL_PLUS = 0xFFFF93CC;
    private static final int OPEN_ANIM_MS = 180;

    static final class Box {
        final int x1, y1, x2, y2;
        Box(int x1, int y1, int x2, int y2) { this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2; }
        boolean contains(double mx, double my) { return mx >= x1 && mx < x2 && my >= y1 && my < y2; }
    }

    // Not final: picking an accent in the menu recolours it right away.
    int colAccent = CrystalClient.getInstance().getThemeManager().getAccent();
    final int colText = CrystalClient.getInstance().getThemeManager().getText();
    final int colMuted = CrystalClient.getInstance().getThemeManager().getMuted();

    final StringBuilder search = new StringBuilder();
    boolean searchFocused = false;
    Box searchBox, closeBox;
    /** The strip's buttons; what each one opens is in {@link #RAIL_ICONS}' order. */
    private final List<Box> railBoxes = new ArrayList<>();
    /** The header's tabs in the order of their labels; empty while the search covers them. */
    final List<Box> tabBoxes = new ArrayList<>();
    /** Where the selected tab's pill is drawn; it slides to the chosen tab. */
    private float tabPillX = -1, tabPillW = 0;

    private final long openedAt = System.currentTimeMillis();

    PanelScreen(Component title) {
        super(title);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** No blur: the game stays in view behind the see-through window. */
    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) super.renderBackground(ctx, mouseX, mouseY, delta);
    }

    // The panel is laid out in "menu pixels" (see CrystalMenu.uiScale), so it
    // keeps one size on screen whatever GUI scale Minecraft is set to, and takes
    // about half the screen, the way Feather's does.
    int menuW() { return Math.round(width / CrystalMenu.uiScale()); }
    int menuH() { return Math.round(height / CrystalMenu.uiScale()); }
    // Size and place of the part right of the strip.
    int panelW() { return Math.min(menuW() - 24 - RAIL, Math.max(270, Math.min(560, Math.round(menuW() * 0.62f)))); }
    int panelH() { return Math.min(menuH() - 24, Math.max(170, Math.min(350, Math.round(menuH() * 0.68f)))); }
    int panelX() { return Math.round(width / 2f - (panelW() + RAIL) / 2f) + RAIL; }
    int panelY() { return Math.round(height / 2f - panelH() / 2f); }

    float open() { return GuiRender.spring(Math.min(1f, (System.currentTimeMillis() - openedAt) / (float) OPEN_ANIM_MS)); }
    float panelScale() { return (0.98f + 0.02f * open()) * CrystalMenu.uiScale(); }

    /** Where the scaled panel starts, on a whole screen pixel: half a pixel off blurs every letter. */
    static float offset(int size, float scale) {
        float px = (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        return Math.round(size / 2f * (1f - scale) * px) / px;
    }

    double[] toPanel(double mouseX, double mouseY) {
        float scale = panelScale();
        return new double[]{(mouseX - offset(width, scale)) / scale, (mouseY - offset(height, scale)) / scale};
    }

    /** Dims the world and draws the panel; everything up to {@link #endPanel} is in menu pixels. */
    void beginPanel(GuiGraphics ctx) {
        colAccent = CrystalClient.getInstance().getThemeManager().getAccent();
        ctx.fill(0, 0, width, height, GuiRender.withAlpha(0xFF050506, Math.round(0x2E * open())));
        float scale = panelScale();
        GuiRender.setPixels(0);
        ctx.pose().pushMatrix();
        ctx.pose().translate(offset(width, scale), offset(height, scale));
        ctx.pose().scale(scale, scale);
        GuiRender.setPixels(Math.round(CrystalMenu.uiScale() * GuiRender.pixels()));
        int x1 = panelX() - RAIL, y1 = panelY(), w = panelW() + RAIL, h = panelH();
        float px = GuiRender.pixels();
        var picture = CrystalMenu.wallpaper() ? dev.crystal.client.util.Wallpaper.panel(Math.round(w * px), Math.round(h * px), Math.round(14 * px)) : null;
        GuiRender.onPicture = picture != null;
        if (picture == null) {
            surface(ctx, x1, y1, x1 + w, y1 + h, 14, colAccent);
        } else {
            ctx.blit(RenderPipelines.GUI_TEXTURED, picture, x1, y1, 0f, 0f, w, h, w, h, w, h, 0xFFFFFFFF);
            GuiRender.roundedRect(ctx, x1, y1, x1 + w, y1 + h, 14, CrystalMenu.wallpaperShade());
            GuiRender.roundedOutline(ctx, x1, y1, x1 + w, y1 + h, 14, GuiRender.withAlpha(colAccent, 0x66));
        }
    }

    void endPanel(GuiGraphics ctx) {
        ctx.pose().popMatrix();
        GuiRender.setPixels(0);
        GuiRender.onPicture = false;
    }

    /** What every Blossom window is made of: black glass with a quiet hairline. */
    static void surface(GuiGraphics ctx, int x1, int y1, int x2, int y2, int radius, int accent) {
        GuiRender.roundedRect(ctx, x1, y1, x2, y2, radius, 0xC4080809);
        GuiRender.roundedOutline(ctx, x1, y1, x2, y2, radius, 0x24FFFFFF);
    }

    /** A small button: filled in the accent when {@code on}, a quiet pill otherwise. */
    static void chip(GuiGraphics ctx, Box box, String label, boolean on, boolean hover, int accent) {
        int fill = on ? GuiRender.blend(accent, 0xFFFFFFFF, hover ? 0.15f : 0f) : GuiRender.tone(accent, hover ? 0.2f : 0.11f);
        GuiRender.pill(ctx, box.x1, box.y1, box.x2, box.y2, fill);
        if (!on) GuiRender.pillOutline(ctx, box.x1, box.y1, box.x2, box.y2, GuiRender.tone(accent, hover ? 0.5f : 0.26f));
        GuiRender.text(ctx, label, box.x1 + (box.x2 - box.x1 - GuiRender.width(label)) / 2, box.y1 + (box.y2 - box.y1 - 8) / 2,
                on ? GuiRender.onAccent(accent) : hover ? GuiRender.INK : 0xFFCFC6CB);
    }

    /** A round icon button with a hairline; lights up under the pointer. */
    static void roundButton(GuiGraphics ctx, Box box, boolean hover, int hoverTint) {
        int cx = (box.x1 + box.x2) / 2, cy = (box.y1 + box.y2) / 2, r = (box.x2 - box.x1) / 2;
        GuiRender.circle(ctx, cx, cy, r, hover ? hoverTint : 0x0DFFFFFF);
        GuiRender.roundedOutline(ctx, box.x1, box.y1, box.x2, box.y2, r, hover ? 0x33FFFFFF : 0x16FFFFFF);
    }

    void renderCloseButton(GuiGraphics ctx, int px, int py, int pw, int mx, int my) {
        closeBox = new Box(px + pw - 26, py + 8, px + pw - 8, py + 26);
        boolean hover = closeBox.contains(mx, my);
        roundButton(ctx, closeBox, hover, GuiRender.withAlpha(COL_DANGER, 0x33));
        drawIcon(ctx, ICON_CLOSE, closeBox.x1 + 5, closeBox.y1 + 5, hover ? COL_DANGER : colMuted, 1);
    }

    // ---------------------------------------------------------------- the strip on the left

    private static final String[] RAIL_ICONS = {"box", "shirt", "layers", "image", "sparkles", "move", "settings"};
    private static final String[] RAIL_NAMES = {"Module", "Cosmetics", "Profile", "Packs", "Looks", "HUD verschieben", "Client"};

    /** How many of them stand at the top; the rest is at the bottom. */
    private static final int UPPER = 5;

    /** Which of the strip's entries this screen is. */
    abstract int railIndex();

    /** The sign, the menus below it, and HUD and menu settings at the bottom. */
    void renderRail(GuiGraphics ctx, int mx, int my) {
        int x = panelX() - RAIL, y = panelY(), bottom = y + panelH();
        ctx.fill(panelX() - 1, y + 1, panelX(), bottom - 1, 0x12FFFFFF);
        GuiRender.sign(ctx, x + 8, y + 12, 20, colAccent);
        railBoxes.clear();
        // The upper entries move together in a low window.
        int step = Math.min(26, (bottom - 58 - y - 46) / UPPER);
        for (int i = 0; i < RAIL_ICONS.length; i++) {
            int by = i < UPPER ? y + 46 + i * step : bottom - 58 + (i - UPPER) * 26;
            Box box = new Box(x + 7, by, x + 29, by + (i < UPPER ? Math.min(22, step) : 22));
            railBoxes.add(box);
            boolean here = i == railIndex(), hover = box.contains(mx, my);
            if (here || hover) GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 8, here ? GuiRender.withAlpha(colAccent, 0x59) : 0x14FFFFFF);
            GuiRender.icon(ctx, RAIL_ICONS[i], box.x1 + 5, (box.y1 + box.y2) / 2 - 6, 12, here ? 0xFFFFFFFF : hover ? colText : colMuted);
            if (hover && !here) {
                int w = GuiRender.width(RAIL_NAMES[i]) + 14;
                GuiRender.roundedRect(ctx, x - w - 4, by + 2, x - 4, by + 20, 6, 0xF0101012);
                GuiRender.text(ctx, RAIL_NAMES[i], x - w + 3, by + 7, colText);
            }
        }
    }

    /** Opens what was clicked in the strip; false when the click was somewhere else. */
    boolean clickRail(double mx, double my) {
        for (int i = 0; i < railBoxes.size(); i++) {
            if (!railBoxes.get(i).contains(mx, my)) continue;
            switch (i) {
                case 0 -> minecraft.setScreen(new CrystalClientScreen());
                case 1 -> { if (railIndex() != 1) minecraft.setScreen(new CosmeticsScreen()); }
                case 2 -> { if (railIndex() != 2) minecraft.setScreen(new ProfilesScreen()); }
                case 3 -> { if (railIndex() != 3) minecraft.setScreen(new PacksScreen()); }
                case 4 -> { if (railIndex() != 4) minecraft.setScreen(new LooksScreen()); }
                case 5 -> minecraft.setScreen(new HudEditorScreen());
                default -> {
                    CrystalClientScreen menu = new CrystalClientScreen();
                    minecraft.setScreen(menu);
                    menu.openSettingsForTest("BlossomMenu");
                }
            }
            return true;
        }
        return false;
    }

    boolean insideWindow(double mx, double my) {
        return mx >= panelX() - RAIL && mx < panelX() + panelW() && my >= panelY() && my < panelY() + panelH();
    }

    // ---------------------------------------------------------------- the header

    /** Where the title's line ends on the right; what a screen puts beside the search starts left of this. */
    int headerRight() { return searchBox.x1 - 8; }

    /**
     * Title with a line below it, search and close; under them the tabs with a sliding pill.
     * {@code counts} may be null, {@code selected} is -1 for none.
     */
    void renderHeader(GuiGraphics ctx, String title, String below, String[] labels, int[] counts, int selected, int mx, int my, float dt) {
        int px = panelX(), py = panelY(), pw = panelW();
        tabBoxes.clear();
        renderCloseButton(ctx, px, py, pw, mx, my);
        GuiRender.heading(ctx, title, px + PAD, py + 9, 1.2f, colText);
        GuiRender.scaledText(ctx, below, px + PAD, py + 22, 0.85f, colMuted);

        int sw = Math.max(70, Math.min(150, pw * 3 / 10));
        searchBox = new Box(closeBox.x1 - 6 - sw, py + 8, closeBox.x1 - 6, py + 26);
        boolean searchHover = searchBox.contains(mx, my);
        GuiRender.pill(ctx, searchBox.x1, searchBox.y1, searchBox.x2, searchBox.y2, searchFocused ? 0x55000000 : searchHover ? 0x14FFFFFF : 0x0AFFFFFF);
        GuiRender.pillOutline(ctx, searchBox.x1, searchBox.y1, searchBox.x2, searchBox.y2, searchFocused ? colAccent : GuiRender.withAlpha(colAccent, searchHover ? 0x99 : 0x59));
        drawIcon(ctx, ICON_SEARCH, searchBox.x1 + 6, searchBox.y1 + 5, searchFocused ? colAccent : colMuted, 1);
        boolean empty = search.length() == 0;
        String caret = searchFocused && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "";
        GuiRender.text(ctx, GuiRender.trimToWidth(empty ? "Suchen" : search.toString(), sw - 28) + (empty ? "" : caret),
                searchBox.x1 + 18, searchBox.y1 + 5, empty ? colMuted : colText);

        // The tabs, shrinking the font if they don't fit; the selected one is a pill that slides there.
        int natural = 0;
        for (int i = 0; i < labels.length; i++) natural += tabWidth(labels, counts, i);
        int room = pw - 2 * PAD - 2 * (labels.length - 1);
        float fs = natural <= room ? 1f : Math.max(0.6f, room / (float) natural);
        int tx = px + PAD, ty = py + 37;
        for (int i = 0; i < labels.length; i++) {
            int tw = Math.round(tabWidth(labels, counts, i) * fs);
            tabBoxes.add(new Box(tx, ty, tx + tw, ty + 16));
            tx += tw + 2;
        }
        if (selected >= 0) {
            Box box = tabBoxes.get(selected);
            if (tabPillX < 0) { tabPillX = box.x1; tabPillW = box.x2 - box.x1; }
            tabPillX = GuiRender.approach(tabPillX, box.x1, dt, 18f);
            tabPillW = GuiRender.approach(tabPillW, box.x2 - box.x1, dt, 18f);
            GuiRender.pill(ctx, Math.round(tabPillX), ty, Math.round(tabPillX + tabPillW), ty + 16, GuiRender.withAlpha(colAccent, 0x4D));
            GuiRender.pillOutline(ctx, Math.round(tabPillX), ty, Math.round(tabPillX + tabPillW), ty + 16, colAccent);
        }
        for (int i = 0; i < labels.length; i++) {
            Box box = tabBoxes.get(i);
            boolean hover = box.contains(mx, my), on = i == selected;
            if (!on && hover) GuiRender.pill(ctx, box.x1, box.y1, box.x2, box.y2, 0x12FFFFFF);
            int textY = box.y1 + (fs < 1f ? 5 : 4), textX = box.x1 + Math.round(8 * fs);
            GuiRender.scaledText(ctx, labels[i], textX, textY, fs, on || hover ? colText : 0xFFCFC6CB);
            if (counts != null) GuiRender.scaledText(ctx, String.valueOf(counts[i]), textX + Math.round((GuiRender.width(labels[i]) + 4) * fs), textY, fs,
                    GuiRender.withAlpha(on ? colText : colMuted, 0xB0));
        }
    }

    private static int tabWidth(String[] labels, int[] counts, int i) {
        return GuiRender.width(labels[i]) + 16 + (counts == null ? 0 : 4 + GuiRender.width(String.valueOf(counts[i])));
    }

    // ================================================================ icons (textures/gui/icon)

    static final String ICON_SEARCH = "search";
    static final String ICON_GEAR = "settings";
    static final String ICON_BACK = "arrow_left";
    static final String ICON_CLOSE = "x";
    static final String ICON_LOCK = "lock";
    static final String ICON_STAR = "star";
    static final String ICON_PERSON = "user";

    /** An icon 8 GUI pixels wide, times {@code scale}. */
    static void drawIcon(GuiGraphics ctx, String name, int x, int y, int color, int scale) {
        GuiRender.icon(ctx, name, x, y, 8 * scale, color);
    }
}
