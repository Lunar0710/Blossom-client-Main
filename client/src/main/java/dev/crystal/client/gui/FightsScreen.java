package dev.crystal.client.gui;

import dev.crystal.client.module.misc.StreamerUtils;
import dev.crystal.client.util.FightLog;
import dev.crystal.client.util.FightLog.Fight;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Every fight the Kampfbericht wrote down, and how it stands against each player. */
public class FightsScreen extends PanelScreen {

    private static final int ROW = 30, GAP = 4;
    private static final String[] TABS = {"Kämpfe", "Gegner"};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm"), DAY = DateTimeFormatter.ofPattern("dd.MM.");

    /** One player: {won, lost, open, hits, swings}. */
    private record Rival(String name, int[] sums) {
        int fights() { return sums[0] + sums[1] + sums[2]; }
    }

    private int tab = 0;
    private float scroll = 0;
    private int shownRows = 0;
    private boolean clearing = false;
    private Box clearBox, contentBox;
    private long lastFrame = System.nanoTime();

    public FightsScreen() { super(dev.crystal.client.util.Lang.literal("Kämpfe")); }

    public void showTabForTest(int index) { tab = index; }

    @Override
    int railIndex() { return -1; }

    private boolean matches(String name) { return search.isEmpty() || name.toLowerCase(Locale.ROOT).contains(search.toString().toLowerCase(Locale.ROOT)); }

    private static List<Rival> rivals() {
        Map<String, Rival> all = new LinkedHashMap<>();
        for (Fight f : FightLog.all()) {
            int[] s = all.computeIfAbsent(f.opponent(), n -> new Rival(n, new int[5])).sums();
            s[f.result() == FightLog.WON ? 0 : f.result() == FightLog.LOST ? 1 : 2]++;
            s[3] += f.hits();
            s[4] += f.swings();
        }
        List<Rival> list = new ArrayList<>(all.values());
        list.sort((a, b) -> b.fights() - a.fights());
        return list;
    }

    private static String when(long at) {
        var time = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault());
        return time.toLocalDate().equals(LocalDate.now()) ? "Heute " + CLOCK.format(time) : DAY.format(time) + " " + CLOCK.format(time);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        beginPanel(ctx);
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) Math.round(p[0]), my = (int) Math.round(p[1]);
        int px = panelX(), py = panelY(), pw = panelW(), ph = panelH();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        List<Fight> fights = FightLog.all();
        List<Rival> rivals = rivals();
        int won = 0, lost = 0;
        for (Fight f : fights) { if (f.result() == FightLog.WON) won++; else if (f.result() == FightLog.LOST) lost++; }
        String below = won + " gewonnen, " + lost + " verloren" + (won + lost == 0 ? "" : ", " + Math.round(100f * won / (won + lost)) + " % Siege");
        renderRail(ctx, mx, my);
        renderHeader(ctx, "Kämpfe", below, TABS, new int[]{fights.size(), rivals.size()}, tab, mx, my, dt);

        contentBox = new Box(px, py + HEADER_H, px + pw, py + ph - 32);
        ctx.enableScissor(contentBox.x1, contentBox.y1, contentBox.x2, contentBox.y2);
        int x1 = px + PAD, x2 = px + pw - PAD, y = contentBox.y1 + 2 - Math.round(scroll);
        shownRows = 0;
        if (tab == 0) {
            for (int i = fights.size() - 1; i >= 0; i--) {
                Fight f = fights.get(i);
                if (!matches(f.opponent())) continue;
                if (y + ROW > contentBox.y1 && y < contentBox.y2) fightRow(ctx, f, x1, y, x2);
                y += ROW + GAP;
                shownRows++;
            }
        } else {
            for (Rival r : rivals) {
                if (!matches(r.name)) continue;
                if (y + ROW > contentBox.y1 && y < contentBox.y2) rivalRow(ctx, r, x1, y, x2);
                y += ROW + GAP;
                shownRows++;
            }
        }
        if (shownRows == 0) {
            GuiRender.text(ctx, fights.isEmpty() ? "Noch kein Kampf." : "Kein Gegner heißt so.", x1, y + 8, colText);
            if (fights.isEmpty()) GuiRender.text(ctx, "Solange das Modul Kampfbericht an ist, steht hier jeder Kampf gegen Spieler.", x1, y + 24, colMuted);
        }
        ctx.disableScissor();
        scroll = Math.min(scroll, maxScroll());

        String label = clearing ? "Wirklich alle löschen?" : "Liste leeren";
        clearBox = new Box(x1, py + ph - 27, x1 + GuiRender.width(label) + 20, py + ph - 9);
        if (!fights.isEmpty()) chip(ctx, clearBox, label, clearing, clearBox.contains(mx, my), clearing ? COL_DANGER : colAccent);
        endPanel(ctx);
    }

    private void base(GuiGraphics ctx, int color, int x1, int y, int x2) {
        GuiRender.roundedRect(ctx, x1, y, x2, y + ROW, 7, 0x59000000);
        GuiRender.pill(ctx, x1 + 6, y + 7, x1 + 9, y + ROW - 7, color);
    }

    private void fightRow(GuiGraphics ctx, Fight f, int x1, int y, int x2) {
        int color = FightCard.color(f.result());
        base(ctx, color, x1, y, x2);
        String[][] cells = {{String.valueOf(f.hits()), "Treffer"}, {f.accuracy() + "%", "Quote"}, {String.valueOf(f.combo()), "Combo"}, {String.valueOf(f.taken()), "Kassiert"}, {f.time(), "Dauer"}};
        int left = cells(ctx, cells, y, x2);
        GuiRender.text(ctx, GuiRender.trimToWidth(StreamerUtils.censor(f.opponent()), left - x1 - 20), x1 + 16, y + 6, colText);
        String word = FightCard.word(f.result());
        GuiRender.scaledText(ctx, word, x1 + 16, y + 18, 0.8f, color);
        GuiRender.scaledText(ctx, when(f.at()), x1 + 16 + GuiRender.scaledWidth(word, 0.8f) + 6, y + 18, 0.8f, colMuted);
    }

    private void rivalRow(GuiGraphics ctx, Rival r, int x1, int y, int x2) {
        int[] s = r.sums;
        base(ctx, s[0] > s[1] ? FightCard.WON : s[0] < s[1] ? FightCard.LOST : FightCard.OPEN, x1, y, x2);
        int quota = s[4] == 0 ? 0 : Math.round(100f * Math.min(s[3], s[4]) / s[4]);
        int left = cells(ctx, new String[][]{{String.valueOf(s[0]), "Siege"}, {String.valueOf(s[1]), "Verloren"}, {quota + "%", "Quote"}}, y, x2);
        GuiRender.text(ctx, GuiRender.trimToWidth(StreamerUtils.censor(r.name), left - x1 - 20), x1 + 16, y + 6, colText);
        // Wins in green, the rest of the decided fights in red.
        int bx = x1 + 16, bw = Math.min(120, left - bx - 10), decided = s[0] + s[1];
        GuiRender.pill(ctx, bx, y + 20, bx + bw, y + 23, decided == 0 ? 0x1FFFFFFF : FightCard.LOST);
        int green = decided == 0 ? 0 : Math.round(bw * s[0] / (float) decided);
        if (green > 2) GuiRender.pill(ctx, bx, y + 20, bx + green, y + 23, FightCard.WON);
    }

    /** Numbers with their names below, from the right; gives back where they start. */
    private int cells(GuiGraphics ctx, String[][] cells, int y, int x2) {
        int w = Math.min(44, (x2 - panelX() - 110) / cells.length), x = x2 - 6 - w * cells.length;
        for (int i = 0; i < cells.length; i++) {
            int middle = x + i * w + w / 2;
            GuiRender.text(ctx, cells[i][0], middle - GuiRender.width(cells[i][0]) / 2, y + 6, colText);
            GuiRender.scaledText(ctx, cells[i][1], middle - GuiRender.scaledWidth(cells[i][1], 0.7f) / 2, y + 18, 0.7f, colMuted);
        }
        return x;
    }

    private float maxScroll() { return contentBox == null ? 0 : Math.max(0, shownRows * (ROW + GAP) - (contentBox.y2 - contentBox.y1)); }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double[] p = toPanel(click.x(), click.y());
        double mx = p[0], my = p[1];
        if (closeBox == null || clearBox == null) return true; // not drawn yet
        boolean asked = clearing;
        clearing = false;
        if (closeBox.contains(mx, my) || !insideWindow(mx, my)) { onClose(); return true; }
        if (clickRail(mx, my)) return true;
        searchFocused = searchBox.contains(mx, my);
        for (int i = 0; i < tabBoxes.size(); i++) if (tabBoxes.get(i).contains(mx, my)) { tab = i; scroll = 0; }
        if (clearBox.contains(mx, my) && !FightLog.all().isEmpty()) {
            if (asked) FightLog.clear(); else clearing = true;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) vertical * 24f));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (!searchFocused || !input.isAllowedChatCharacter()) return super.charTyped(input);
        if (input.codepoint() >= 32 && search.length() < 24) { search.append((char) input.codepoint()); scroll = 0; }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (searchFocused && key != GLFW.GLFW_KEY_ESCAPE) {
            if (key == GLFW.GLFW_KEY_BACKSPACE && search.length() > 0) search.deleteCharAt(search.length() - 1);
            return true;
        }
        if (dev.crystal.client.module.misc.CrystalMenu.isKey(key)) { onClose(); return true; }
        return super.keyPressed(input);
    }
}
