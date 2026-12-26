package dev.crystal.client.module.render;

import dev.crystal.client.util.ColorUtil;
import dev.crystal.client.gui.GuiRender;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CombatTracker;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/**
 * A short X around the crosshair for every hit the server accepted (see
 * CombatTracker), like the hit marker in shooters. Swings that miss or bounce
 * off an opponent's hit cooldown show nothing, so it tells you which hits
 * counted. Drawn by CrystalHUD.
 */
public class HitMarker extends Module {

    private static final String CROSS = "X", ARROWS = "Pfeile", RING = "Ring", BLOSSOM = "Blüte";

    private String style = CROSS;
    private int color = 0xFFFFFFFF, killColor = 0xFFFF4FAB;
    private float durationMs = 260f;
    private float size = 4f;
    private boolean pop = true, edge = true;

    public HitMarker() {
        super("HitMarker", "Zeichen am Fadenkreuz, wenn ein Treffer wirklich zählt. Beim Kill in eigener Farbe", ModuleCategory.RENDER);
    }

    public void draw(GuiGraphics ctx, int width, int height) {
        long now = System.currentTimeMillis(), hit = CombatTracker.lastHitAt(), kill = CombatTracker.lastKillAt();
        // A kill stays twice as long.
        boolean killed = kill != 0 && now - kill <= durationMs * 2;
        if (!killed && (hit == 0 || now - hit > durationMs)) return;
        draw(ctx, width / 2f, height / 2f, killed ? (now - kill) / (durationMs * 2) : (now - hit) / durationMs, killed);
    }

    /** {@code age}: 0 the moment it lands, 1 when it is gone. */
    public void draw(GuiGraphics ctx, float cx, float cy, float age, boolean kill) {
        // Full for the first third, then it fades; it springs in from one and a half times its size.
        float seen = Math.min(1f, (1f - age) * 1.5f), grow = pop ? 1f + 0.5f * (float) Math.pow(1f - Math.min(1f, age * 4f), 2) : 1f;
        int ink = ColorUtil.scaleAlpha(0xFF000000 | (kill ? killColor : color), seen), dark = edge ? ColorUtil.scaleAlpha(0xFF000000, seen * 0.55f) : 0;
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        // Four steps per GUI pixel, so slanted lines and rings come out smooth.
        ctx.pose().scale(grow * (kill ? 1.25f : 1f) / 4f, grow * (kill ? 1.25f : 1f) / 4f);
        int len = Math.round(size * 4);
        if (BLOSSOM.equals(style)) {
            GuiRender.rotate(ctx, age * 0.6f);
            if (dark != 0) GuiRender.blossomMark(ctx, 0, 0, len * 3.4f + 6, dark);
            GuiRender.blossomMark(ctx, 0, 0, len * 3.4f, ink);
        } else if (RING.equals(style)) {
            int dots = 28, r = 10 + len;
            for (int i = 0; i < dots * 2; i++) {
                int c = i < dots ? dark : ink;
                if (c == 0) continue;
                double a = Math.PI * 2 * (i % dots) / dots;
                GuiRender.circle(ctx, (int) Math.round(Math.sin(a) * r), (int) Math.round(Math.cos(a) * r), i < dots ? 3 : 2, c);
            }
        } else {
            GuiRender.rotate(ctx, (float) Math.PI / 4);
            for (int i = 0; i < 4; i++) {
                if (ARROWS.equals(style)) {
                    // Points towards the middle, wider with every step out.
                    for (int step = 0; step < len; step++) {
                        int half = 1 + step / 3;
                        if (dark != 0) ctx.fill(-half - 1, 13 + step, half + 1, 14 + step, dark);
                        ctx.fill(-half, 13 + step, half, 14 + step, ink);
                    }
                } else {
                    if (dark != 0) ctx.fill(-3, 13, 3, 17 + len, dark);
                    ctx.fill(-2, 14, 2, 16 + len, ink);
                }
                GuiRender.rotate(ctx, (float) Math.PI / 2);
            }
        }
        ctx.pose().popMatrix();
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = v, List.of(CROSS, ARROWS, RING, BLOSSOM)),
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFFFFFFF),
                new ColorSetting("Farbe beim Kill", () -> killColor, v -> killColor = v, 0xFFFF4FAB),
                new SliderSetting("Dauer (ms)", () -> durationMs, v -> durationMs = v, 80f, 600f, 20f, 0),
                new SliderSetting("Größe", () -> size, v -> size = v, 2f, 8f, 1f, 0),
                new BooleanSetting("Aufspringen", () -> pop, v -> pop = v, true),
                new BooleanSetting("Dunkler Rand", () -> edge, v -> edge = v, true));
    }
}
