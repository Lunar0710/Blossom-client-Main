package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.hud.HudModule;
import net.minecraft.client.gui.GuiGraphics;

/** Making a HUD element larger or smaller by pulling one of its corners; the corner across from it stays where it is. */
final class HudResize {
    /** How far from a corner the pointer still gets hold of it, outside and inside the element. */
    private static final int OUTSIDE = 5, INSIDE = 4;

    private final HudModule module;
    /** Bit 1: a right corner, bit 2: a lower one. */
    private final int corner;
    private final float scale;
    private final double stayX, stayY, wayX, wayY;

    private HudResize(HudModule module, int corner) {
        this.module = module;
        this.corner = corner;
        this.scale = module.getScale();
        int[] b = bounds(module);
        stayX = (corner & 1) != 0 ? b[0] : b[2];
        stayY = (corner & 2) != 0 ? b[1] : b[3];
        wayX = (b[2] - b[0]) * ((corner & 1) != 0 ? 1 : -1);
        wayY = (b[3] - b[1]) * ((corner & 2) != 0 ? 1 : -1);
    }

    private static int[] bounds(HudModule module) { return CrystalClient.getInstance().getHud().bounds(module); }

    /** The corner under the pointer, or -1. */
    static int cornerAt(HudModule module, double mx, double my) {
        // Its size comes from its keys, not from a scale.
        if (module instanceof dev.crystal.client.module.hud.Keystrokes) return -1;
        int[] b = bounds(module);
        int w = b[2] - b[0], h = b[3] - b[1];
        if (w < 4 || h < 4) return -1;
        // In a small element the middle is for moving it.
        int inX = Math.min(INSIDE, w / 4), inY = Math.min(INSIDE, h / 3);
        for (int i = 3; i >= 0; i--) {
            double dx = (i & 1) != 0 ? mx - b[2] : b[0] - mx, dy = (i & 2) != 0 ? my - b[3] : b[1] - my;
            if (dx >= -inX && dx <= OUTSIDE && dy >= -inY && dy <= OUTSIDE) return i;
        }
        return -1;
    }

    /** Gets hold of the corner under the pointer, or null. */
    static HudResize grab(HudModule module, double mx, double my) {
        int corner = cornerAt(module, mx, my);
        return corner < 0 ? null : new HudResize(module, corner);
    }

    /** The pointer moved: as large as it is far along the way from the corner that stays. */
    void drag(double mx, double my, int width, int height) {
        double part = ((mx - stayX) * wayX + (my - stayY) * wayY) / (wayX * wayX + wayY * wayY);
        float before = module.getScale();
        int x = module.getX(), y = module.getY();
        module.setScale((float) (scale * part));
        settle();
        int[] b = bounds(module);
        if (b[0] >= 0 && b[1] >= 0 && b[2] <= width && b[3] <= height || module.getScale() <= before) return;
        // It would leave the screen: as large as it was.
        module.setScale(before);
        module.setPosition(x, y);
    }

    private void settle() {
        int[] b = bounds(module);
        module.setPosition(module.getX() + (int) stayX - ((corner & 1) != 0 ? b[0] : b[2]), module.getY() + (int) stayY - ((corner & 2) != 0 ? b[1] : b[3]));
    }

    HudModule module() { return module; }
    int corner() { return corner; }

    /** A small square on every corner, a larger one where the pointer is. */
    static void draw(GuiGraphics ctx, HudModule module, int hot, int accent) {
        if (module instanceof dev.crystal.client.module.hud.Keystrokes) return;
        int[] b = bounds(module);
        for (int i = 0; i < 4; i++) {
            int x = (i & 1) != 0 ? b[2] + 1 : b[0] - 1, y = (i & 2) != 0 ? b[3] + 1 : b[1] - 1, r = i == hot ? 3 : 2;
            ctx.fill(x - r, y - r, x + r, y + r, 0xFF000000 | accent);
            ctx.fill(x - r + 1, y - r + 1, x + r - 1, y + r - 1, i == hot ? 0xFFFFFFFF : 0xFF120A0F);
        }
    }
}
