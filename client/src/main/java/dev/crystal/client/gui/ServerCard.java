package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.net.CrystalNet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * One server in the multiplayer list as a card: its picture, name and message on the left,
 * players, ping and a button to join on the right, and the friends who are on it.
 * MixinServerCard puts it in place of vanilla's row, which still does the pinging.
 */
public final class ServerCard {

    public static final int ROW = 52;
    private static final int GAP = 4, ICON = 36, JOIN_W = 62;

    private ServerCard() {}

    /** As wide as the window allows, up to a width that still reads as one line. */
    public static int rowWidth(int listWidth) { return Math.max(220, Math.min(430, listWidth - 56)); }

    // Not called render(GuiGraphics, int, ...), which the build renames on 26.2.
    public static void draw(GuiGraphics ctx, ServerData data, Identifier picture, int x, int y, int w, int mx, int my,
                            boolean selected, boolean up, boolean down) {
        Minecraft mc = Minecraft.getInstance();
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        int h = ROW - GAP, x2 = x + w, y2 = y + h;
        boolean hover = mx >= x && mx < x2 && my >= y && my < y2;
        List<CrystalNet.Friend> friends = CrystalNet.friendsOn(data.ip);

        // Solid: vanilla's row of the frame that starts the ping lies under it.
        int left = GuiRender.blend(0xFF110C0F, accent, hover ? 0.12f : 0.04f), right = GuiRender.blend(0xFF110C0F, accent, hover ? 0.3f : 0.12f);
        GuiRender.sideways(ctx, x, y, x2, y2, 8, left, right);
        GuiRender.roundedOutline(ctx, x, y, x2, y2, 8, selected ? accent : GuiRender.withAlpha(accent, hover ? 0x99 : 0x38));

        int ix = x + 6, iy = y + 6;
        ctx.blit(RenderPipelines.GUI_TEXTURED, picture, ix, iy, 0f, 0f, ICON, ICON, ICON, ICON);
        if (hover && mx < ix + ICON + 4 && (up || down)) {
            ctx.fill(ix, iy, ix + ICON, iy + ICON, 0xB0000000);
            boolean top = my < y + h / 2;
            if (up) arrow(ctx, ix + ICON / 2, iy + 10, -1, top ? accent : 0xFFFFFFFF);
            if (down) arrow(ctx, ix + ICON / 2, iy + ICON - 10, 1, !top ? accent : 0xFFFFFFFF);
        }

        int jx = x2 - 8 - JOIN_W, jy = y + h / 2 - 9;
        boolean over = overJoin(x, y, w, mx, my);
        GuiRender.pill(ctx, jx, jy, jx + JOIN_W, jy + 18, over ? GuiRender.blend(accent, 0xFFFFFFFF, 0.2f) : hover || selected ? accent : GuiRender.withAlpha(accent, 0x40));
        String join = GuiRender.trimToWidth("Beitreten", JOIN_W - 8);
        GuiRender.text(ctx, join, jx + (JOIN_W - GuiRender.width(join)) / 2, jy + 5, hover || selected ? GuiRender.onAccent(accent) : 0xFFFFFFFF);

        // Players over ping, both ending left of the button.
        int edge = jx - 10;
        var state = data.state();
        boolean there = state == ServerData.State.SUCCESSFUL || state == ServerData.State.INCOMPATIBLE;
        String count = there && data.players != null ? number(data.players.online()) + " / " + number(data.players.max()) : "";
        String ping = switch (state) {
            case SUCCESSFUL -> Math.max(0, data.ping) + " ms";
            case UNREACHABLE -> "Offline";
            case INCOMPATIBLE -> GuiRender.clean(data.version == null ? "?" : data.version.getString());
            default -> "Sucht";
        };
        ping = GuiRender.trimToWidth(ping, 70);
        int pingColor = switch (state) {
            case SUCCESSFUL -> pingColor(data.ping);
            case UNREACHABLE, INCOMPATIBLE -> PanelScreen.COL_DANGER;
            default -> 0xFF9A8A93;
        };
        int cw = GuiRender.width(count), pw = GuiRender.width(ping), side = Math.max(cw + 12, pw + 9);
        if (!count.isEmpty()) {
            GuiRender.icon(ctx, "user", edge - cw - 12, y + 13, 8, 0xFFB9A7B0);
            GuiRender.text(ctx, count, edge - cw, y + 13, 0xFFF4EDF1);
        }
        int py = count.isEmpty() ? y + h / 2 - 4 : y + 27;
        GuiRender.circle(ctx, edge - pw - 6, py + 4, 2, pingColor);
        GuiRender.text(ctx, ping, edge - pw, py, pingColor);

        int tx = ix + ICON + 9, room = edge - side - 8 - tx;
        GuiRender.boldText(ctx, trimBold(data.name, room), tx, y + 7, 0xFFFFFFFF);
        // The server's message keeps its own colours and Minecraft's letters.
        if (data.motd != null && room > 20) {
            float scale = 0.85f;
            var lines = mc.font.split(data.motd, Math.round(room / scale));
            int shown = Math.min(lines.size(), friends.isEmpty() ? 2 : 1);
            for (int i = 0; i < shown; i++) {
                ctx.pose().pushMatrix();
                ctx.pose().translate(tx, y + 19 + i * 10);
                ctx.pose().scale(scale, scale);
                ctx.drawString(mc.font, lines.get(i), 0, 0, 0xFFA8A0A4, false);
                ctx.pose().popMatrix();
            }
        }
        if (friends.isEmpty()) return;
        int fx = tx, fy = y + 31;
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < friends.size(); i++) {
            if (i < 4) {
                AccountMenu.face(ctx, friends.get(i).name(), fx, fy, 10, accent, 255);
                fx += 12;
            }
            names.append(i == 0 ? "" : ", ").append(friends.get(i).name());
        }
        GuiRender.scaledText(ctx, GuiRender.trimToWidth(names.toString(), Math.round((tx + room - fx - 3) / 0.85f)), fx + 3, fy + 2, 0.85f, GuiRender.blend(accent, 0xFFFFFFFF, 0.45f));
    }

    private static void arrow(GuiGraphics ctx, int cx, int cy, int down, int color) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        GuiRender.rotate(ctx, down * (float) Math.PI / 2);
        GuiRender.icon(ctx, "chevron_right", -6, -6, 12, color);
        ctx.pose().popMatrix();
    }

    private static String trimBold(String name, int room) {
        String s = GuiRender.clean(name);
        if (GuiRender.boldWidth(s) <= room) return s;
        while (!s.isEmpty() && GuiRender.boldWidth(s + "…") > room) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    static boolean overJoin(int x, int y, int w, double mx, double my) {
        int jx = x + w - 8 - JOIN_W, jy = y + (ROW - GAP) / 2 - 9;
        return mx >= jx && mx < jx + JOIN_W && my >= jy && my < jy + 18;
    }

    /** What a click on the card means: join, up, down, or null for just choosing it. */
    public static String clicked(int x, int y, int w, double mx, double my, boolean up, boolean down) {
        if (overJoin(x, y, w, mx, my)) return "join";
        if (mx >= x + ICON + 10) return null;
        boolean top = my < y + (ROW - GAP) / 2.0;
        return top && up ? "up" : !top && down ? "down" : "join";
    }

    public static int pingColor(long ping) { return ping < 80 ? 0xFF4CD98A : ping < 160 ? 0xFFFFD166 : 0xFFFF6B6B; }

    private static String number(int n) { return String.format(Locale.GERMANY, "%,d", n); }

    public static void join(Screen from, ServerData data) {
        ConnectScreen.startConnecting(from, Minecraft.getInstance(), ServerAddress.parseString(data.ip), data, false, null);
    }
}
