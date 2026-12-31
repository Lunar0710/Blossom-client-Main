package dev.crystal.client.module.render;

import dev.crystal.client.gui.GuiRender;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * How far the attack has charged, at the crosshair, in place of Minecraft's own
 * indicator (MixinInGameHud switches that one off and draws this).
 */
public class AttackIndicator extends Module {

    private static final String BAR = "Balken", RING = "Ring", PERCENT = "Prozent";
    private static final int DOTS = 24;

    private String style = BAR;
    private float size = 100f, distance = 10f, opacity = 100f;
    private int color = 0xFFFFFFFF, readyColor = 0xFFFF4FAB;
    private boolean track = true, always = true, rainbow = false;

    public AttackIndicator() {
        super("AttackIndicator", "Zeigt am Fadenkreuz, wie weit dein Schlag geladen ist", ModuleCategory.RENDER);
    }

    /** {@code part}: 0 right after a hit, 1 fully charged. */
    public void draw(GuiGraphics ctx, float part, float cx, float cy) {
        part = Math.max(0f, Math.min(1f, part));
        boolean ready = part >= 1f;
        if (ready && !always) return;
        int ink = ColorUtil.withAlphaPercent(rainbow ? ColorUtil.rainbow(2f) : ready ? readyColor : color, opacity);
        int dark = track ? ColorUtil.withAlphaPercent(0xFF000000, opacity * 0.5f) : 0;
        float scale = size / 100f;
        ctx.pose().pushMatrix();
        if (PERCENT.equals(style)) {
            String text = Math.round(part * 100) + "%";
            float s = 0.8f * scale;
            ctx.pose().translate(cx - GuiRender.scaledWidth(text, s) / 2f, cy + distance);
            if (track) GuiRender.scaledText(ctx, text, 1, 1, s, dark);
            GuiRender.scaledText(ctx, text, 0, 0, s, ink);
        } else if (RING.equals(style)) {
            // Dots that light up clockwise, a quarter of a GUI pixel fine.
            ctx.pose().translate(cx, cy);
            ctx.pose().scale(scale / 4f, scale / 4f);
            float r = Math.max(5f, distance) * 4f;
            int lit = Math.round(part * DOTS);
            for (int i = 0; i < DOTS; i++) {
                int c = i < lit ? ink : dark;
                if (c == 0) continue;
                double a = Math.PI * 2 * i / DOTS;
                GuiRender.circle(ctx, (int) Math.round(Math.sin(a) * r), (int) Math.round(-Math.cos(a) * r), 4, c);
            }
        } else {
            bar(ctx, part, cx, cy + distance, scale, ink, dark);
        }
        ctx.pose().popMatrix();
    }

    /** What stands in for Minecraft's indicator when only the crosshair is replaced. */
    public static void plain(GuiGraphics ctx, float part, float cx, float cy) {
        if (part >= 1f) return;
        ctx.pose().pushMatrix();
        bar(ctx, part, cx, cy + 10, 1f, 0xFFFFFFFF, 0x80000000);
        ctx.pose().popMatrix();
    }

    /** 24 GUI pixels long, drawn at half scale so its ends are round. */
    private static void bar(GuiGraphics ctx, float part, float cx, float y, float scale, int ink, int dark) {
        ctx.pose().translate(cx, y);
        ctx.pose().scale(scale / 2f, scale / 2f);
        if (dark != 0) GuiRender.pill(ctx, -25, -1, 25, 7, dark);
        if (part > 0f) GuiRender.pill(ctx, -24, 0, -24 + Math.max(6, Math.round(48 * part)), 6, ink);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Style", () -> style, v -> style = v, List.of(BAR, RING, PERCENT)),
                new SliderSetting("Size", () -> size, v -> size = v, 50f, 200f, 10f, 0),
                new SliderSetting("Distance", () -> distance, v -> distance = v, 4f, 30f, 1f, 0),
                new ColorSetting("Color", () -> color, v -> color = v, 0xFFFFFFFF),
                new ColorSetting("Farbe wenn bereit", () -> readyColor, v -> readyColor = v, 0xFFFF4FAB),
                new BooleanSetting("Rainbow", () -> rainbow, v -> rainbow = v, false),
                new SliderSetting("Opacity", () -> opacity, v -> opacity = v, 10f, 100f, 5f, 0),
                new BooleanSetting("Dunkle Spur", () -> track, v -> track = v, true),
                new BooleanSetting("Bleibt wenn bereit", () -> always, v -> always = v, true));
    }
}
