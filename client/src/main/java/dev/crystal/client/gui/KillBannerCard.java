package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.hud.KillBanner;
import dev.crystal.client.module.misc.StreamerUtils;
import dev.crystal.client.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;

/** Draws the Kill-Banner: the blossom with a lit petal per kill, the title and who it was. */
final class KillBannerCard {

    static final int W = 160, H = 66;
    private static final int FLOWER = 34, FLOWER_Y = 20;

    private KillBannerCard() {}

    static void draw(GuiGraphics ctx, KillBanner module, boolean editor) {
        boolean sample = !module.isShown();
        if (sample && !editor) return;
        float s = module.getScale();
        int x = module.getX(), y = module.getY();
        if (x == KillBanner.START_X && y == KillBanner.START_Y) {
            x = Math.round((ctx.guiWidth() - W * s) / 2f);
            y = Math.round(ctx.guiHeight() - 76 - H * s);
            // To drag it, the editor needs the place it really has.
            if (editor) module.setPosition(x, y);
        }
        int streak = sample ? 3 : module.streak(), lit = Math.min(5, streak);
        float age = sample ? 1200f : module.age(), in = sample ? 1f : GuiRender.spring(Math.min(1f, age / 320f));
        float seen = sample ? 1f : Math.max(0f, Math.min(1f, Math.min(age / 120f, (module.lifeMs() - age) / 350f)));
        if (seen < 0.03f) return;
        int accent = module.ownColor() != 0 ? module.ownColor() : CrystalClient.getInstance().getThemeManager().getAccent() | 0xFF000000;

        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y + (1f - in) * 10f);
        ctx.pose().scale(s, s);
        // A band that runs out to both sides.
        int panel = ColorUtil.scaleAlpha(module.panelColor(0xC0070708), seen), none = panel & 0x00FFFFFF, line = ColorUtil.scaleAlpha(accent, seen);
        int half = Math.round(W / 2f * Math.max(0.2f, Math.min(1f, in)));
        GuiRender.sideways(ctx, W / 2 - half, 39, W / 2, H, 0, none, panel);
        GuiRender.sideways(ctx, W / 2, 39, W / 2 + half, H, 0, panel, none);
        GuiRender.sideways(ctx, W / 2 - half, 38, W / 2, 39, 0, line & 0x00FFFFFF, line);
        GuiRender.sideways(ctx, W / 2, 38, W / 2 + half, 39, 0, line, line & 0x00FFFFFF);

        GuiRender.glow(ctx, W / 2, FLOWER_Y, 26, accent, 0.5f * seen);
        float fresh = sample ? 1f : Math.max(0f, Math.min(1f, (age - 140f) / 260f));
        ctx.pose().pushMatrix();
        ctx.pose().translate(W / 2f, FLOWER_Y);
        // Petal 0 points up. From the full blossom on it turns once when it opens.
        GuiRender.rotate(ctx, (float) (-Math.PI / 2 - (1f - in) * 0.9 - (streak >= 5 && !sample ? (1f - smooth(age / 900f)) * Math.PI * 2 : 0)));
        for (int i = 0; i < 5; i++) {
            GuiRender.blossomPart(ctx, i, FLOWER, FLOWER, ColorUtil.scaleAlpha(0xFF3A353C, seen));
            if (i >= lit) continue;
            // The newest petal opens last; past five, all of them beat once.
            boolean newest = i == lit - 1 || streak > 5;
            float open = newest ? Math.max(0f, GuiRender.spring(fresh)) : 1f;
            if (open > 0.05f) GuiRender.blossomPart(ctx, i, FLOWER * open, FLOWER, ColorUtil.scaleAlpha(accent, seen));
        }
        GuiRender.blossomPart(ctx, 5, FLOWER, FLOWER, ColorUtil.scaleAlpha(0xFFFFFFFF, seen));
        ctx.pose().popMatrix();

        // Loose petals fly off a full blossom.
        float fly = (age - 200f) / 1100f;
        if (streak >= 5 && !sample && fly > 0f && fly < 1f) for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + 0.3;
            float far = 16f + (26f + 8f * (i % 3)) * (1f - (1f - fly) * (1f - fly));
            GuiRender.flower(ctx, false, W / 2f + (float) Math.cos(a) * far * 1.3f, FLOWER_Y + (float) Math.sin(a) * far * 0.6f + 12f * fly * fly,
                    7f, (float) a + fly * 4f, ColorUtil.scaleAlpha(accent, seen * (1f - fly)));
        }

        String title = KillBanner.title(streak), name = StreamerUtils.censor(sample ? "Steve_PvP" : module.opponent());
        int white = ColorUtil.scaleAlpha(module.getEffectiveTextColor() | 0xFF000000, seen);
        boolean named = !name.isEmpty();
        GuiRender.boldText(ctx, title, (W - GuiRender.boldWidth(title)) / 2, named ? 43 : 48, white);
        if (named) {
            String shown = GuiRender.trimToWidth(name, 130);
            GuiRender.scaledText(ctx, shown, (W - GuiRender.scaledWidth(shown, 0.85f)) / 2, 54, 0.85f, ColorUtil.scaleAlpha(0xFFC2C0C8, seen));
        }
        ctx.pose().popMatrix();
    }

    private static float smooth(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }
}
