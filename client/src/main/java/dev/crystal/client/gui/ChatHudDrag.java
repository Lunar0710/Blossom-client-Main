package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.hud.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * Moving the HUD while the chat is open: hold an element and drag it, or a corner for its size. The
 * mouse is read once per frame, so the chat itself still gets every click.
 * Minecraft's own parts stay put here, the chat being one of them.
 */
public final class ChatHudDrag {

    private static HudModule dragging;
    private static HudResize resizing;
    private static int grabX, grabY;
    private static boolean held;
    private static Screen open;

    private ChatHudDrag() {}

    public static void frame(Screen chat, GuiGraphics ctx, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (CrystalClient.getInstance() == null || mc.level == null) return;
        boolean down = dev.crystal.client.util.Keys.leftDown(mc);
        // A button already down when the chat opens grabs nothing.
        if (open != chat) {
            open = chat;
            held = down;
        }
        // The line one types in belongs to the chat.
        HudModule hit = dragging != null ? dragging : mouseY >= chat.height - 14 ? null : at(mouseX, mouseY);
        if (down && !held && hit != null) {
            dragging = hit;
            resizing = HudResize.grab(hit, mouseX, mouseY);
            grabX = mouseX - hit.getX();
            grabY = mouseY - hit.getY();
        }
        held = down;
        if (!down) drop();
        if (resizing != null) resizing.drag(mouseX, mouseY, chat.width, chat.height);
        else if (dragging != null) HudEditorScreen.place(dragging, mouseX - grabX, mouseY - grabY, false, chat.width, chat.height);
        if (hit == null) return;
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        int[] b = CrystalClient.getInstance().getHud().bounds(hit);
        GuiRender.roundedOutline(ctx, b[0] - 2, b[1] - 2, b[2] + 2, b[3] + 2, 4, GuiRender.withAlpha(accent, dragging != null ? 0xFF : 0xA0));
        if (dragging == null || resizing != null) HudResize.draw(ctx, hit, resizing != null ? resizing.corner() : HudResize.cornerAt(hit, mouseX, mouseY), accent);
    }

    /** Let go, or the chat is gone: the new place is saved. */
    public static void drop() {
        if (dragging == null) return;
        dragging = null;
        resizing = null;
        CrystalClient.getInstance().getConfigManager().save();
    }

    /** The topmost element under the pointer. */
    private static HudModule at(int mx, int my) {
        CrystalHUD hud = CrystalClient.getInstance().getHud();
        HudModule found = null;
        for (Module m : CrystalClient.getInstance().getModuleManager().getModules()) {
            if (!(m instanceof HudModule module) || !m.isEnabled()) continue;
            int[] b = hud.bounds(module);
            if (b[2] - b[0] > 2 && mx >= b[0] - 1 && mx <= b[2] + 1 && my >= b[1] - 1 && my <= b[3] + 1 || HudResize.cornerAt(module, mx, my) >= 0) found = module;
        }
        return found;
    }
}
