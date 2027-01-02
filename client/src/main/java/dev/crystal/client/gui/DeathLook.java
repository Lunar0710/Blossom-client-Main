package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.util.CombatTracker;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The death screen in Blossom's look: who it was, with how much health they had
 * left, and how the fight went. All of it is noted when the screen opens, since
 * the killer walks off and heals afterwards.
 */
public final class DeathLook {

    private final long openedAt = System.currentTimeMillis();
    private final String title, cause;
    private String killer;
    private PlayerInfo info;
    private float health = -1, max = 20;
    private double distance = -1;
    private final List<String[]> numbers = new ArrayList<>();

    public DeathLook(Component title, Component cause) {
        this.title = title.getString();
        this.cause = cause == null ? "" : cause.getString();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        var source = mc.player.getLastDamageSource();
        LivingEntity by = source != null && source.getEntity() instanceof LivingEntity living && living != mc.player ? living : null;
        if (by != null) killer = by.getName().getString();
        // Some servers don't say who hit; their message in the chat still names the player.
        if (by == null && mc.getConnection() != null) {
            String self = mc.getUser().getName();
            for (PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
                String name = p.getProfile().name();
                if (name.length() < 3 || name.equals(self) || !this.cause.matches("(?s).*(?<!\\w)" + java.util.regex.Pattern.quote(name) + "(?!\\w).*")) continue;
                killer = name;
                info = p;
                if (mc.level != null) for (Player other : mc.level.players()) if (other.getUUID().equals(p.getProfile().id())) by = other;
                break;
            }
        }
        if (by != null) {
            health = by.getHealth() + by.getAbsorptionAmount();
            max = Math.max(1f, by.getMaxHealth());
            distance = Math.sqrt(mc.player.distanceToSqr(by));
            if (info == null && by instanceof Player && mc.getConnection() != null) info = mc.getConnection().getPlayerInfo(by.getUUID());
        }
        CombatTracker.Round round = CombatTracker.current() != null ? CombatTracker.current() : CombatTracker.sinceRoundMs() < 5000 ? CombatTracker.lastRound() : null;
        if (round != null) {
            numbers.add(new String[]{String.valueOf(round.longestCombo()), "Beste Combo"});
            numbers.add(new String[]{String.valueOf(round.hits()), "Deine Treffer"});
            numbers.add(new String[]{round.accuracy() + " %", "Trefferquote"});
        }
        numbers.add(new String[]{String.valueOf(mc.player.getScore()), "Punkte"});
    }

    public static void backdrop(GuiGraphics ctx, int width, int height) {
        ctx.fillGradient(0, 0, width, height, 0x9012060C, 0xE01E0614);
    }

    /** {@code buttons}: where vanilla's first button stands; everything here ends above it. */
    public void draw(GuiGraphics ctx, int width, int height, int buttons) {
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        float in = GuiRender.spring(Math.min(1f, (System.currentTimeMillis() - openedAt) / 600f));
        int a = Math.round(255 * Math.max(0f, Math.min(1f, in)));
        if (a < 4) return;
        GuiRender.petals(ctx, width, height, accent, in);

        int cx = width / 2, bottom = buttons - 12, w = Math.min(260, width - 40), x = cx - w / 2;
        // The numbers, side by side.
        int each = w / numbers.size();
        for (int i = 0; i < numbers.size(); i++) {
            String[] n = numbers.get(i);
            int mid = x + each * i + each / 2;
            GuiRender.boldText(ctx, n[0], mid - GuiRender.boldWidth(n[0]) / 2, bottom - 19, GuiRender.withAlpha(0xFFFFFFFF, a));
            String label = GuiRender.trimToWidth(n[1], Math.round((each - 4) / 0.8f));
            GuiRender.scaledText(ctx, label, mid - GuiRender.scaledWidth(label, 0.8f) / 2, bottom - 8, 0.8f, GuiRender.withAlpha(0xFFB9A7B0, a));
        }
        int y = bottom - 28;
        if (killer != null) {
            y -= 32;
            GuiRender.sideways(ctx, x, y, x + w, y + 30, 8, GuiRender.withAlpha(0xFF150C11, Math.round(a * 0.92f)), GuiRender.withAlpha(GuiRender.blend(0xFF150C11, accent, 0.28f), Math.round(a * 0.92f)));
            GuiRender.roundedOutline(ctx, x, y, x + w, y + 30, 8, GuiRender.withAlpha(accent, a / 2));
            if (info != null) net.minecraft.client.gui.components.PlayerFaceRenderer.draw(ctx, info.getSkin(), x + 6, y + 6, 18);
            else GuiRender.icon(ctx, "swords", x + 8, y + 8, 14, GuiRender.withAlpha(accent, a));
            GuiRender.boldText(ctx, GuiRender.trimToWidth(killer, w - 120), x + 31, y + 5, GuiRender.withAlpha(0xFFFFFFFF, a));
            String from = distance < 0 ? "hat dich besiegt" : String.format(Locale.ROOT, "%.1f m", distance);
            GuiRender.scaledText(ctx, from, x + 31, y + 17, 0.85f, GuiRender.withAlpha(0xFFB9A7B0, a));
            if (health >= 0) {
                String hp = String.format(Locale.ROOT, "%.1f", health / 2f);
                int bw = 64, bx = x + w - 8 - bw;
                GuiRender.icon(ctx, "heart", bx, y + 6, 8, GuiRender.withAlpha(0xFFFF5C7A, a));
                GuiRender.text(ctx, hp, bx + 11, y + 6, GuiRender.withAlpha(0xFFFFFFFF, a));
                GuiRender.pill(ctx, bx, y + 19, bx + bw, y + 23, GuiRender.withAlpha(0xFFFFFFFF, a / 5));
                int filled = Math.round(bw * Math.min(1f, health / max));
                if (filled >= 4) GuiRender.pill(ctx, bx, y + 19, bx + filled, y + 23, GuiRender.withAlpha(0xFFFF5C7A, a));
            }
        }
        // The cause as the server words it, then the title; a blossom above them where there is room.
        y -= 14;
        String why = GuiRender.trimToWidth(GuiRender.clean(cause), width - 30);
        GuiRender.text(ctx, why, cx - GuiRender.width(why) / 2, y, GuiRender.withAlpha(0xFFE9D5DF, a));
        float scale = 1.9f;
        y -= 22;
        GuiRender.heading(ctx, title, cx - GuiRender.boldWidth(title) * scale / 2, y, scale, GuiRender.withAlpha(0xFFFFFFFF, a));
        int size = Math.min(44, (y - 10));
        if (size >= 20) GuiRender.flower(ctx, true, cx, y - 6 - size / 2f, size * (0.6f + 0.4f * in), (1f - in) * -2f, GuiRender.withAlpha(GuiRender.blend(accent, 0xFFFFFFFF, 0.5f), a));
    }
}
