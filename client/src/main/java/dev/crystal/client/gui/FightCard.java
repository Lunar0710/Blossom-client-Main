package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.hud.FightReport;
import dev.crystal.client.module.misc.StreamerUtils;
import dev.crystal.client.util.ColorUtil;
import dev.crystal.client.util.FightLog;
import net.minecraft.client.gui.GuiGraphics;

/** Draws the Kampfbericht's card. */
final class FightCard {

    static final int W = 176, H = 62;
    static final int WON = 0xFF3DBE7A, LOST = 0xFFE5484D, OPEN = 0xFFA3A1A8;
    private static final FightLog.Fight SAMPLE = new FightLog.Fight("Steve_PvP", FightLog.WON, 18, 25, 6, 9, 42_000, 0);

    private FightCard() {}

    static int color(int result) { return result == FightLog.WON ? WON : result == FightLog.LOST ? LOST : OPEN; }
    static String word(int result) { return result == FightLog.WON ? "Gewonnen" : result == FightLog.LOST ? "Verloren" : "Abgebrochen"; }

    static void draw(GuiGraphics ctx, FightReport module, boolean editor) {
        FightLog.Fight fight = module.shown();
        boolean sample = fight == null;
        if (sample && !editor) return;
        if (sample) fight = SAMPLE;
        // In from above, out by fading.
        float in = sample ? 1f : GuiRender.spring(Math.min(1f, module.age() / 260f)), out = sample ? 1f : Math.min(1f, (module.lifeMs() - module.age()) / 400f);
        float seen = Math.max(0f, Math.min(1f, Math.min(in, out)));
        int accent = CrystalClient.getInstance().getThemeManager().getAccent(), text = ColorUtil.scaleAlpha(module.getEffectiveTextColor() | 0xFF000000, seen), quiet = ColorUtil.scaleAlpha(0xFFA3A1A8, seen);
        int state = ColorUtil.scaleAlpha(color(fight.result()), seen);
        if (seen < 0.03f) return;
        float s = module.getScale();
        ctx.pose().pushMatrix();
        ctx.pose().translate(module.getX(), module.getY() - (1f - in) * 14f);
        ctx.pose().scale(s, s);
        GuiRender.roundedRect(ctx, 0, 0, W, H, module.panelCorners(8), ColorUtil.scaleAlpha(module.panelColor(0xE0070708), seen));
        GuiRender.roundedOutline(ctx, 0, 0, W, H, 8, ColorUtil.scaleAlpha(GuiRender.withAlpha(color(fight.result()), 0x66), seen));
        GuiRender.boldText(ctx, word(fight.result()), 9, 8, state);
        GuiRender.scaledText(ctx, fight.time(), W - 9 - GuiRender.scaledWidth(fight.time(), 0.85f), 8, 0.85f, quiet);
        int[] record = sample ? new int[]{3, 1} : FightLog.record(fight.opponent());
        String stand = record[0] + " : " + record[1];
        int standX = W - 9 - GuiRender.scaledWidth(stand, 0.85f);
        GuiRender.scaledText(ctx, stand, standX, 20, 0.85f, ColorUtil.scaleAlpha(accent, seen));
        String name = GuiRender.trimToWidth("gegen " + StreamerUtils.censor(fight.opponent()), Math.round((standX - 15) / 0.85f));
        GuiRender.scaledText(ctx, name, 9, 20, 0.85f, text);
        String[] values = {String.valueOf(fight.hits()), fight.accuracy() + "%", String.valueOf(fight.combo()), String.valueOf(fight.taken())}, names = {"Treffer", "Quote", "Combo", "Kassiert"};
        int cell = (W - 18 - 9) / 4;
        for (int i = 0; i < 4; i++) {
            int x = 9 + i * (cell + 3);
            GuiRender.roundedRect(ctx, x, 32, x + cell, H - 7, 4, ColorUtil.scaleAlpha(0x14FFFFFF, seen));
            GuiRender.text(ctx, values[i], x + (cell - GuiRender.width(values[i])) / 2, 35, text);
            GuiRender.scaledText(ctx, names[i], x + (cell - GuiRender.scaledWidth(names[i], 0.65f)) / 2, 46, 0.65f, quiet);
        }
        ctx.pose().popMatrix();
    }
}
