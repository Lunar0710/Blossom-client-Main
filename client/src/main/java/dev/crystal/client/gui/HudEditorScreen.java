package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.hud.HudModule;
import dev.crystal.client.module.hud.VanillaHud;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * What Right Shift opens: the HUD stays live on screen and every enabled HUD
 * element can be dragged into place, resized with the mouse wheel, or
 * right-clicked for its settings. Every element is named, the one under the
 * pointer carries a settings and an off button. A small window in the middle
 * leads to the modules, the cosmetics and the settings and is gone while
 * something is being dragged. Escape leaves.
 *
 * Elements snap to a small grid (not while Shift is held) and to the screen's centre lines and edges, so
 * rows of HUD text line up without typing X/Y numbers.
 */
public class HudEditorScreen extends Screen {

    private static final int SNAP = 4;
    private static final int EDGE = 4;
    private static final int HUB_W = 156;

    private final int accent;

    private static final int BADGE = 13;
    private int gearX, removeX, badgeY = -100;
    private HudModule dragging = null;
    private int grabDX, grabDY;
    private boolean guideX, guideY;

    private PanelScreen.Box hub, modules, cosmetics, settings;
    private float modulesHover;
    private long lastFrame = System.currentTimeMillis();

    public HudEditorScreen() {
        super(Component.literal("HUD"));
        accent = CrystalClient.getInstance().getThemeManager().getAccent();
    }

    @Override
    protected void init() {
        super.init();
        for (HudModule module : hudModules()) CrystalClient.getInstance().getHud().bringBack(module, width, height);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        // No blur: the point of this screen is seeing the HUD over the real game.
        // Opened from the main menu there is none: a piece of world stands in for it.
        if (minecraft.level == null) GuiRender.scene(context, 0, 0, width, height);
        context.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void onClose() {
        CrystalClient.getInstance().getConfigManager().save();
        super.onClose();
    }

    private List<HudModule> hudModules() {
        List<HudModule> list = new ArrayList<>();
        for (Module m : CrystalClient.getInstance().getModuleManager().getModules()) {
            if (m instanceof HudModule hud && m.isEnabled()) list.add(hud);
            if (m instanceof VanillaHud vanilla && m.isEnabled()) list.addAll(vanilla.parts);
        }
        return list;
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        CrystalHUD hud = CrystalClient.getInstance().getHud();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        // Centre guides while dragging something onto the middle.
        if (dragging != null) {
            if (guideX) ctx.fill(width / 2, 0, width / 2 + 1, height, GuiRender.withAlpha(accent, 0xAA));
            if (guideY) ctx.fill(0, height / 2, width, height / 2 + 1, GuiRender.withAlpha(accent, 0xAA));
        }

        // Outline every element and write its name underneath, so the whole
        // layout can be read at a glance rather than one box at a time. The one
        // under the pointer gets the accent and its two small buttons.
        HudModule hovered = dragging != null ? dragging : overChrome(mouseX, mouseY) ? null : elementAt(mouseX, mouseY);
        // Names only go where they fit: stacked text lines sit 12px apart, and
        // a name under each would land on the next element and hide both.
        List<int[]> taken = new ArrayList<>();
        for (HudModule module : hudModules()) taken.add(hud.bounds(module));
        for (HudModule module : hudModules()) {
            int[] b = hud.bounds(module);
            boolean active = module == hovered;
            int color = GuiRender.withAlpha(active ? accent : GuiRender.blend(0xFFFFFFFF, 0xFF000000 | accent, 0.45f), active ? 0xFF : 0x80);
            if (active) ctx.fill(b[0], b[1], b[2], b[3], GuiRender.withAlpha(accent, 0x22));
            dashedRect(ctx, b[0] - 1, b[1] - 1, b[2] + 1, b[3] + 1, color);

            String name = active
                    ? module.getName() + "  " + Math.round(module.getScale() * 100) + "%"
                    : module.getName();
            int ly = b[3] + 2;
            if (ly + 9 > height) ly = b[1] - 11;
            int[] label = {b[0] - 2, ly - 1, b[0] + GuiRender.width(name) + 3, ly + 9};
            boolean fits = true;
            for (int[] other : taken) {
                if (label[0] < other[2] && label[2] > other[0] && label[1] < other[3] && label[3] > other[1]) {
                    fits = false;
                    break;
                }
            }
            if (active || fits) {
                GuiRender.roundedRect(ctx, label[0], label[1], label[2], label[3], 2, active ? GuiRender.withAlpha(accent, 0xFF) : 0x99120A0F);
                GuiRender.text(ctx, name, b[0], ly, active ? GuiRender.onAccent(accent) : 0xFFD9CCD3);
                // Placed names count as taken, so two names never share a spot.
                if (!active) taken.add(label);
            }

            if (active) {
                // Settings and "switch this off", at the top corners of the box.
                gearX = b[0] - 1;
                removeX = b[2] + 1 - BADGE;
                badgeY = Math.max(0, b[1] - 1 - BADGE - 2);
                drawBadge(ctx, gearX, badgeY, mouseX, mouseY, accent, true);
                drawBadge(ctx, removeX, badgeY, mouseX, mouseY, PanelScreen.COL_DANGER, false);
            }
        }
        if (hovered == null) badgeY = -100;

        layoutChrome();
        if (dragging != null) return;
        renderHub(ctx, mouseX, mouseY, dt);
    }

    private void layoutChrome() {
        int cx = width / 2, x1 = cx - HUB_W / 2, y1 = height / 2 - 50;
        hub = new PanelScreen.Box(x1, y1, x1 + HUB_W, y1 + 100);
        modules = new PanelScreen.Box(x1 + 10, y1 + 38, x1 + HUB_W - 10, y1 + 58);
        cosmetics = new PanelScreen.Box(x1 + 10, y1 + 64, cx - 2, y1 + 80);
        settings = new PanelScreen.Box(cx + 2, y1 + 64, x1 + HUB_W - 10, y1 + 80);
    }

    /** The window in the middle: the lettering, the way to the modules, and the two smaller ones. */
    private void renderHub(GuiGraphics ctx, int mouseX, int mouseY, float dt) {
        GuiRender.roundedRect(ctx, hub.x1, hub.y1, hub.x2, hub.y2, 10, 0xA0080809); // denser: HUD elements lie right behind it
        PanelScreen.surface(ctx, hub.x1, hub.y1, hub.x2, hub.y2, 10, accent);
        GuiRender.logo(ctx, width / 2, hub.y1 + 9, 108, 1f);
        modulesHover = GuiRender.approach(modulesHover, modules.contains(mouseX, mouseY) ? 1f : 0f, dt, 18f);
        GuiRender.menuPill(ctx, modules.x1, modules.y1, modules.x2 - modules.x1, modules.y2 - modules.y1,
                Component.literal("Module"), true, false, modulesHover, 1f, accent);
        if (cosmetics != null) PanelScreen.chip(ctx, cosmetics, "Cosmetics", false, cosmetics.contains(mouseX, mouseY), accent);
        PanelScreen.chip(ctx, settings, "Optionen", false, settings.contains(mouseX, mouseY), accent);
        String help = "Ziehen, Mausrad für die Größe";
        GuiRender.scaledText(ctx, help, (width - GuiRender.scaledWidth(help, 0.75f)) / 2, hub.y2 - 13, 0.75f, GuiRender.ASH);
    }

    /** Whether the pointer is on the window rather than on the HUD behind it. */
    private boolean overChrome(double mx, double my) {
        return hub != null && hub.contains(mx, my);
    }

    /** Topmost element under the mouse; later modules draw on top, so they win. */
    private HudModule elementAt(double mx, double my) {
        CrystalHUD hud = CrystalClient.getInstance().getHud();
        List<HudModule> modules = hudModules();
        for (int i = modules.size() - 1; i >= 0; i--) {
            int[] b = hud.bounds(modules.get(i));
            if (mx >= b[0] - 1 && mx <= b[2] + 1 && my >= b[1] - 1 - (BADGE + 3) && my <= b[3] + 1) return modules.get(i);
        }
        return null;
    }

    /** Minecraft's own pieces share one settings page. */
    private static Module settingsOf(HudModule hit) {
        return hit instanceof VanillaHud.Part ? CrystalClient.getInstance().getModuleManager().get(VanillaHud.class) : hit;
    }

    /** One of the two round buttons on the hovered element: the gear, or the minus. */
    private void drawBadge(GuiGraphics ctx, int x, int y, int mouseX, int mouseY, int color, boolean gear) {
        boolean hover = mouseX >= x && mouseX < x + BADGE && mouseY >= y && mouseY < y + BADGE;
        GuiRender.roundedRect(ctx, x, y, x + BADGE, y + BADGE, 4, hover ? GuiRender.withAlpha(color, 0xFF) : 0xF2120A0F);
        GuiRender.roundedOutline(ctx, x, y, x + BADGE, y + BADGE, 4, GuiRender.withAlpha(color, 0x80));
        int ink = hover ? GuiRender.onAccent(color) : color;
        int cx = x + BADGE / 2, cy = y + BADGE / 2;
        if (gear) {
            // Three sliders, the same drawing the options row uses.
            for (int i = 0; i < 2; i++) {
                int ly = cy - 2 + i * 4;
                ctx.fill(cx - 4, ly, cx + 4, ly + 1, ink);
                ctx.fill(cx - 2 + i * 4, ly - 1, cx + i * 4, ly + 2, ink);
            }
        } else {
            ctx.fill(cx - 4, cy, cx + 4, cy + 1, ink);
        }
    }

    private void dashedRect(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
        for (int x = x1; x < x2; x += 4) {
            ctx.fill(x, y1, Math.min(x + 2, x2), y1 + 1, color);
            ctx.fill(x, y2 - 1, Math.min(x + 2, x2), y2, color);
        }
        for (int y = y1; y < y2; y += 4) {
            ctx.fill(x1, y, x1 + 1, Math.min(y + 2, y2), color);
            ctx.fill(x2 - 1, y, x2, Math.min(y + 2, y2), color);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x(), my = click.y();
        boolean right = click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT;

        if (hub != null && hub.contains(mx, my)) {
            if (modules.contains(mx, my)) minecraft.setScreen(new CrystalClientScreen());
            else if (cosmetics != null && cosmetics.contains(mx, my)) minecraft.setScreen(new CosmeticsScreen());
            else if (settings.contains(mx, my)) {
                CrystalClientScreen menu = new CrystalClientScreen();
                menu.openSettingsForTest("BlossomMenu");
                minecraft.setScreen(menu);
            }
            return true;
        }

        HudModule hit = elementAt(mx, my);
        if (hit == null) return super.mouseClicked(click, doubled);

        // The two buttons on the hovered element, drawn just above its box.
        if (my >= badgeY && my < badgeY + BADGE) {
            if (mx >= gearX && mx < gearX + BADGE) {
                CrystalClientScreen menu = new CrystalClientScreen();
                menu.openSettingsFor(settingsOf(hit));
                minecraft.setScreen(menu);
                return true;
            }
            if (mx >= removeX && mx < removeX + BADGE) {
                hit.setEnabled(false);
                return true;
            }
        }

        if (right) {
            CrystalClientScreen menu = new CrystalClientScreen();
            menu.openSettingsFor(settingsOf(hit));
            minecraft.setScreen(menu);
            return true;
        }
        dragging = hit;
        grabDX = (int) mx - hit.getX();
        grabDY = (int) my - hit.getY();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (dragging == null) return super.mouseDragged(click, deltaX, deltaY);
        boolean[] guides = place(dragging, (int) click.x() - grabDX, (int) click.y() - grabDY, click.hasShiftDown(), width, height);
        guideX = guides[0];
        guideY = guides[1];
        return true;
    }

    /** Moves an element: onto the grid unless {@code free}, onto the centre lines when near, never off the screen. Says which centre lines it sits on. */
    static boolean[] place(HudModule dragging, int x, int y, boolean free, int width, int height) {
        CrystalHUD hud = CrystalClient.getInstance().getHud();
        if (!free) {
            x = Math.round(x / (float) SNAP) * SNAP;
            y = Math.round(y / (float) SNAP) * SNAP;
        }
        dragging.setPosition(x, y);

        // Snap the element's box to the screen centre and keep it on screen.
        int[] b = hud.bounds(dragging);
        int w = b[2] - b[0], h = b[3] - b[1];
        int offX = b[0] - x, offY = b[1] - y;
        int boxX = b[0], boxY = b[1];
        boolean guideX = Math.abs((boxX + w / 2) - width / 2) <= 3;
        boolean guideY = Math.abs((boxY + h / 2) - height / 2) <= 3;
        if (guideX) boxX = width / 2 - w / 2;
        if (guideY) boxY = height / 2 - h / 2;
        int edge = dragging instanceof VanillaHud.Part ? 0 : EDGE; // the hotbar belongs on the very edge
        boxX = Math.max(edge, Math.min(width - edge - w, boxX));
        boxY = Math.max(edge, Math.min(height - edge - h, boxY));
        dragging.setPosition(boxX - offX, boxY - offY);
        return new boolean[]{guideX, guideY};
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = null;
        guideX = guideY = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudModule hit = elementAt(mouseX, mouseY);
        if (hit == null || verticalAmount == 0) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        hit.setScale(hit.getScale() + (verticalAmount > 0 ? 0.1f : -0.1f));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (key == dev.crystal.client.module.misc.CrystalMenu.key() || key == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }
}
