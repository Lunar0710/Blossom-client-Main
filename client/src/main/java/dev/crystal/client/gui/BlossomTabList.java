package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.misc.TabList;
import dev.crystal.client.net.CrystalNet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

/**
 * The player list in Blossom's look. Names, header and footer are drawn as the
 * server coloured them. Servers that build a whole page out of made-up players
 * keep their order, or their page would fall apart.
 */
public final class BlossomTabList {

    private static final int ROW = 11, HEAD = 8, MOST_ROWS = 20;
    private static final Pattern REAL = Pattern.compile("[A-Za-z0-9_]{2,16}");

    private record Line(PlayerInfo info, Component name, int nameW, String score, int scoreW, String ping, int pingW, boolean friend, boolean real) {}

    private BlossomTabList() {}

    public static void draw(GuiGraphics ctx, int width, int height, TabList module, List<PlayerInfo> players, Function<PlayerInfo, Component> names,
                            Component header, Component footer, Scoreboard scoreboard, Objective objective) {
        Minecraft mc = Minecraft.getInstance();
        var font = mc.font;
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        if (players.isEmpty()) return;

        boolean page = false;
        List<Line> lines = new ArrayList<>(players.size());
        for (PlayerInfo p : players) {
            String plain = p.getProfile().name();
            boolean real = REAL.matcher(plain).matches();
            page |= !real;
            Component name = names.apply(p);
            String score = "";
            if (objective != null && real) {
                ReadOnlyScoreInfo info = scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(p.getProfile()), objective);
                if (info != null) score = info.formatValue(objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT)).getString();
                if (!score.isEmpty() && objective.getRenderType() == net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.HEARTS) score += " ❤";
            }
            String ping = !real ? "" : p.getLatency() < 0 ? "–" : p.getLatency() > 9999 ? "9999" : String.valueOf(p.getLatency());
            lines.add(new Line(p, name, font.width(name), score, font.width(score), ping, module.numbers() ? GuiRender.scaledWidth(ping, 0.85f) : 5,
                    real && CrystalNet.isFriend(plain), real));
        }
        // Stable, so friends and the others keep the server's order among themselves.
        if (module.friendsFirst() && !page) lines.sort(java.util.Comparator.comparing(l -> !l.friend));

        int columns = 1;
        while ((lines.size() + columns - 1) / columns > MOST_ROWS) columns++;
        int rows = (lines.size() + columns - 1) / columns;
        int nameW = 0, scoreW = 0, pingW = 0;
        for (Line l : lines) {
            nameW = Math.max(nameW, l.nameW);
            scoreW = Math.max(scoreW, l.scoreW);
            pingW = Math.max(pingW, l.pingW);
        }
        int headW = module.heads() ? HEAD + 4 : 0;
        int cell = 4 + headW + nameW + (scoreW > 0 ? 8 + scoreW : 0) + 8 + pingW + 4;
        int table = columns * cell + (columns - 1) * 4;
        int textRoom = Math.max(table, Math.min(width - 60, 300));
        List<FormattedCharSequence> top = header == null ? List.of() : font.split(header, textRoom), low = footer == null ? List.of() : font.split(footer, textRoom);
        int inner = table;
        for (FormattedCharSequence s : top) inner = Math.max(inner, font.width(s));
        for (FormattedCharSequence s : low) inner = Math.max(inner, font.width(s));
        int w = inner + 16, h = 14 + rows * ROW + (top.isEmpty() ? 0 : top.size() * 9 + 5) + (low.isEmpty() ? 0 : low.size() * 9 + 5);

        // A list too big for the window is drawn smaller instead of running out of it.
        float scale = Math.min(1f, Math.min((width - 12) / (float) w, (height - 20) / (float) h));
        ctx.pose().pushMatrix();
        ctx.pose().translate(width / 2f - w * scale / 2f, 10f);
        ctx.pose().scale(scale, scale);
        int shade = Math.round(255 * module.opacity());
        GuiRender.roundedRect(ctx, 0, 0, w, h, 9, GuiRender.withAlpha(0xFF0B080A, shade));
        GuiRender.roundedOutline(ctx, 0, 0, w, h, 9, GuiRender.withAlpha(accent, 0x55));

        int y = 7;
        for (FormattedCharSequence s : top) {
            ctx.drawString(font, s, (w - font.width(s)) / 2, y, 0xFFFFFFFF);
            y += 9;
        }
        if (!top.isEmpty()) y += 5;
        int left = (w - table) / 2;
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            int x = left + i / rows * (cell + 4), ly = y + i % rows * ROW, end = x + cell;
            boolean self = mc.player != null && l.info.getProfile().id().equals(mc.player.getUUID());
            if (self || l.friend) GuiRender.roundedRect(ctx, x, ly, end, ly + ROW - 1, 3, GuiRender.withAlpha(accent, self ? 0x4D : 0x2B));
            else ctx.fill(x, ly, end, ly + ROW - 1, i % rows % 2 == 0 ? 0x12FFFFFF : 0x08FFFFFF);
            int tx = x + 4;
            if (module.heads()) {
                net.minecraft.client.gui.components.PlayerFaceRenderer.draw(ctx, l.info.getSkin(), tx, ly + 1, HEAD);
                tx += headW;
            }
            boolean watching = l.info.getGameMode() == GameType.SPECTATOR;
            ctx.drawString(font, l.name, tx, ly + 1, watching ? 0x90FFFFFF : 0xFFFFFFFF);
            int px = end - 4 - l.pingW;
            if (l.real) {
                int color = l.info.getLatency() < 0 ? 0xFF8A7D84 : ServerCard.pingColor(l.info.getLatency());
                if (module.numbers()) GuiRender.scaledText(ctx, l.ping, px, ly + 2, 0.85f, color);
                else GuiRender.circle(ctx, end - 7, ly + 5, 2, color);
            }
            if (l.scoreW > 0) ctx.drawString(font, l.score, end - 4 - pingW - 8 - l.scoreW, ly + 1, 0xFFFFD166);
        }
        y += rows * ROW;
        if (!low.isEmpty()) y += 5;
        for (FormattedCharSequence s : low) {
            ctx.drawString(font, s, (w - font.width(s)) / 2, y, 0xFFFFFFFF);
            y += 9;
        }
        ctx.pose().popMatrix();
    }
}
