package dev.crystal.client.gui;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.packs.Combos;
import dev.crystal.client.packs.Modrinth;
import dev.crystal.client.packs.PackFiles;
import dev.crystal.client.packs.Packs;
import dev.crystal.client.packs.Slot;
import dev.crystal.client.packs.Thumbs;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Blossom Packs. The first tab takes a whole pack with one click. The next ones
 * mix: on the left the things of that kind (crystal, totem, sword, ...), beside
 * them how each pack draws the chosen one. The last tab fetches more packs from
 * Modrinth, and the saved sets are at the bottom. Beside the grid stands the
 * look so far, with the pack under the pointer tried on. The selection goes into the
 * game when the menu closes, so the reload comes once and not per click.
 */
public class PacksScreen extends PanelScreen {

    private static final String[] TABS = {"Packs", "Crystal PvP", "Waffen", "Rüstung", "Essen", "Optik", "Community", "Modrinth"};
    private static final int WHOLE = 0, BROWSE = TABS.length - 1, SHARED = BROWSE - 1;
    private static final int TILE_W = 100, TILE_H = 82, GAP = 6, ROW = 26, HIT = 34, SETS_H = 28;
    /** What stands for a whole pack on its tile, the most telling first. */
    private static final List<String> FACES = List.of("crystal", "totem", "netherite_sword", "anchor", "gapple", "pearl", "shield", "diamond_sword");
    private static final int MAX_SETS = 8, MAX_NAME = 16;

    private int tab = WHOLE;
    private Slot slot = Slot.ALL.get(0);
    private float scroll, scrollTarget, listScroll, listTarget;
    private long lastFrame = System.currentTimeMillis();
    private String toast;
    private long toastAt;

    /** The set whose name is being typed, and what is typed so far. */
    private String naming;
    private final StringBuilder name = new StringBuilder();

    private List<Modrinth.Hit> hits = List.of();
    private String searched, browseNote = "";
    private long typedAt;
    private final Set<String> loading = new HashSet<>();

    // Where things were drawn last, for the clicks.
    private record Spot(Box box, Runnable click, Runnable rightClick) {}
    private final List<Spot> spots = new ArrayList<>();
    private Box gridBox, listBox;
    /** The pack under the pointer: the look beside the grid shows it before it is taken. */
    private PackFiles hovered;

    /** Searches worth a click in the Modrinth tab: what the chip says and what it searches for. */
    private static final String[][] QUICK = {{"Beliebt", ""}, {"PvP", "pvp"}, {"Crystal", "crystal"}, {"Kurze Schwerter", "short sword"},
            {"Tiefes Feuer", "low fire"}, {"Totem", "totem"}, {"Rüstung", "armor"}, {"Himmel", "sky"}};
    private static final int LOOK_W = 132, CELL = 23;

    public PacksScreen() {
        super(dev.crystal.client.util.Lang.literal("Packs"));
        Packs.open();
    }

    @Override
    int railIndex() { return 3; }

    @Override
    public void removed() {
        finishName();
        Thumbs.clear();
        Packs.release();
        if (Packs.pending()) Packs.apply(line -> CrystalClient.LOGGER.info("[Blossom] Packs: {}", line));
        super.removed();
    }

    /** For the world test's pictures. */
    public void showTabForTest(int index) { showTab(index); }

    private void toast(String text) {
        toast = text;
        toastAt = System.currentTimeMillis();
    }

    private void showTab(int index) {
        tab = Math.floorMod(index, TABS.length);
        search.setLength(0);
        searchFocused = false;
        scroll = scrollTarget = 0;
        listScroll = listTarget = 0;
        if (tab == SHARED) loadCombos();
        if (tab < SHARED && tab != WHOLE) slot = slots(tab).get(0);
    }

    private void pick(Slot chosen) {
        slot = chosen;
        scroll = scrollTarget = 0;
    }

    private static List<Slot> slots(int tab) {
        return Slot.ALL.stream().filter(s -> s.group().equals(TABS[tab])).toList();
    }

    private static PackFiles pack(String file) {
        for (PackFiles p : Packs.all()) if (p.name.equals(file)) return p;
        return null;
    }

    /** The name from Modrinth where there is one; file names are often cryptic. */
    private static String title(PackFiles pack) {
        Packs.Info info = Packs.info(pack);
        return info == null ? pack.title() : info.title();
    }

    /** The packs whose name has what is searched for. */
    private List<PackFiles> found(java.util.function.Predicate<PackFiles> which) {
        String q = search.toString().trim().toLowerCase(Locale.ROOT);
        return Packs.all().stream().filter(which).filter(p -> title(p).toLowerCase(Locale.ROOT).contains(q))
                .sorted(java.util.Comparator.comparing(p -> !Packs.starred(p))).toList();
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        scroll = GuiRender.approach(scroll, scrollTarget, dt, 16f);
        listScroll = GuiRender.approach(listScroll, listTarget, dt, 16f);
        spots.clear();
        hovered = null;

        beginPanel(ctx);
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) Math.round(p[0]), my = (int) Math.round(p[1]);
        renderRail(ctx, mx, my);
        String busy = Packs.fetching();
        renderHeader(ctx, "Packs", busy != null ? "Lädt Packs " + busy
                : Packs.applying() ? "Wird angewendet …" : Packs.pending() ? "Wird beim Schließen angewendet" : Packs.chosen() + " Teile gewählt", TABS, null, tab, mx, my, dt);
        if (tab == BROWSE) renderBrowser(ctx, mx, my);
        else if (tab == SHARED) renderShared(ctx, mx, my);
        else if (tab == WHOLE) renderWhole(ctx, mx, my);
        else renderSlots(ctx, mx, my);
        renderSets(ctx, mx, my);

        if (toast != null && now - toastAt < 2800) {
            int w = GuiRender.width(toast) + 20, x = panelX() + (panelW() - w) / 2, y = panelY() + panelH() - SETS_H - 24;
            GuiRender.pill(ctx, x, y, x + w, y + 18, 0xF20C050A);
            GuiRender.pillOutline(ctx, x, y, x + w, y + 18, colAccent);
            GuiRender.text(ctx, toast, x + 10, y + 5, GuiRender.INK);
        }
        endPanel(ctx);
    }

    /** A chip that does something; returns its left edge. */
    private int button(GuiGraphics ctx, String label, int right, int y, boolean on, int mx, int my, Runnable click) {
        Box box = new Box(right - GuiRender.width(label) - 14, y, right, y + 14);
        chip(ctx, box, label, on, box.contains(mx, my), colAccent);
        spots.add(new Spot(box, click, null));
        return box.x1;
    }

    private int top() { return panelY() + HEADER_H + 8; }
    private int gridBottom() { return panelY() + panelH() - SETS_H; }

    private interface Tile { void draw(int index, Box box, boolean hover); }

    /** A scrolling grid of {@code count} tiles between {@code x1} and {@code x2}. */
    private void grid(GuiGraphics ctx, int x1, int x2, int count, int wide, int mx, int my, Tile tile) {
        int innerW = x2 - x1 - 6, cols = Math.max(2, (innerW + GAP) / (wide + GAP)), w = (innerW - (cols - 1) * GAP) / cols;
        gridBox = new Box(x1, top(), x2, gridBottom());
        float most = scrollLimit((count + cols - 1) / cols * (TILE_H + GAP), gridBox);
        scrollTarget = Mth.clamp(scrollTarget, 0, most);
        scroll = Mth.clamp(scroll, 0, most);
        ctx.enableScissor(x1, gridBox.y1, x2, gridBox.y2);
        for (int i = 0; i < count; i++) {
            int x = x1 + i % cols * (w + GAP), y = gridBox.y1 + i / cols * (TILE_H + GAP) - Math.round(scroll);
            if (y + TILE_H < gridBox.y1 || y > gridBox.y2) continue;
            Box box = new Box(x, y, x + w, y + TILE_H);
            tile.draw(i, box, gridBox.contains(mx, my) && box.contains(mx, my));
        }
        ctx.disableScissor();
        scrollBar(ctx, gridBox, scroll, most);
    }

    /** A tile's plate and, at its foot, the bar with the name: filled once it is chosen, as in the Cosmetics. */
    private void plate(GuiGraphics ctx, Box b, String name, boolean on, boolean hover) {
        GuiRender.roundedRect(ctx, b.x1, b.y1, b.x2, b.y2, 7, GuiRender.tone(colAccent, on ? 0.14f : hover ? 0.1f : 0.06f));
        GuiRender.roundedOutline(ctx, b.x1, b.y1, b.x2, b.y2, 7, on ? colAccent : GuiRender.tone(colAccent, hover ? 0.3f : 0.14f));
        int barY = b.y2 - 21;
        GuiRender.roundedRect(ctx, b.x1 + 5, barY, b.x2 - 5, barY + 16, 5, on ? colAccent : GuiRender.tone(colAccent, hover ? 0.18f : 0.11f));
        String fits = GuiRender.trimToWidth(name, b.x2 - b.x1 - 18);
        GuiRender.text(ctx, fits, (b.x1 + b.x2 - GuiRender.width(fits)) / 2, barY + 4, on ? GuiRender.onAccent(colAccent) : hover ? colText : 0xFFCFC6CB);
    }

    /** Every pack as a tile with three of its things; a click takes all of it. */
    private void renderWhole(GuiGraphics ctx, int mx, int my) {
        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD;
        listBox = null;
        List<PackFiles> list = found(p -> true);
        boolean look = panelW() >= 430 && !Packs.all().isEmpty();
        int right = look ? x2 - LOOK_W - 10 : x2;
        grid(ctx, x1, right, list.size(), 124, mx, my, (i, b, hover) -> {
            PackFiles p = list.get(i);
            if (hover) hovered = p;
            int covered = 0, taken = 0;
            for (Slot s : Slot.ALL) {
                if (!p.covers(s)) continue;
                covered++;
                if (p.name.equals(Packs.choice(s))) taken++;
            }
            boolean on = covered > 0 && taken == covered;
            plate(ctx, b, title(p), on, hover);
            star(ctx, b, p, hover, mx, my);
            List<Slot> faces = faces(p);
            int size = Math.min(34, (b.x2 - b.x1 - 20) / 3), step = size + 5, x = (b.x1 + b.x2 - faces.size() * step + 5) / 2;
            for (Slot s : faces) {
                thumb(ctx, Thumbs.of(s, p), s, x, b.y1 + 8 + (34 - size) / 2, size, size);
                x += step;
            }
            String parts = taken > 0 && !on ? taken + " von " + covered + " Teilen" : covered + (covered == 1 ? " Teil" : " Teile");
            GuiRender.scaledText(ctx, parts, (b.x1 + b.x2 - GuiRender.scaledWidth(parts, 0.75f)) / 2, b.y2 - 32, 0.75f, taken > 0 ? colAccent : colMuted);
            boolean all = on;
            spots.add(new Spot(clip(b, gridBox), () -> {
                if (all) Packs.dropEverywhere(p);
                else Packs.chooseEverywhere(p);
            }, () -> toast(!Packs.shared(p) ? "Liegt im Ordner resourcepacks" : Packs.delete(p) ? title(p) + " gelöscht" : "Wird noch benutzt, nicht gelöscht")));
        });
        if (list.isEmpty()) nothing(ctx, x1, right, mx, my);
        if (look) renderLook(ctx, x2 - LOOK_W, x2, null, mx, my);
    }

    /** The star in a tile's corner: starred packs come first. Has to be asked before the tile itself. */
    private void star(GuiGraphics ctx, Box b, PackFiles p, boolean tileHover, int mx, int my) {
        boolean on = Packs.starred(p);
        if (!on && !tileHover) return;
        Box box = new Box(b.x2 - 17, b.y1 + 2, b.x2 - 2, b.y1 + 17);
        drawIcon(ctx, ICON_STAR, box.x1 + 4, box.y1 + 3, on ? colAccent : box.contains(mx, my) ? colText : colMuted, 1);
        spots.add(new Spot(clip(box, gridBox), () -> Packs.star(p), null));
    }

    /**
     * Everything you hold and wear, as it will look: the selection, or with the
     * pointer on a pack that pack's parts in it. A click goes to the part.
     */
    private void renderLook(GuiGraphics ctx, int x1, int x2, Slot only, int mx, int my) {
        int top = top(), bottom = gridBottom() - 6;
        GuiRender.roundedRect(ctx, x1, top, x2, bottom, 8, GuiRender.tone(colAccent, 0.05f));
        GuiRender.roundedOutline(ctx, x1, top, x2, bottom, 8, GuiRender.tone(colAccent, hovered == null ? 0.14f : 0.4f));
        GuiRender.text(ctx, GuiRender.trimToWidth(hovered == null ? "Dein Look" : title(hovered), x2 - x1 - 14), x1 + 7, top + 6, hovered == null ? colText : colAccent);

        int foot = bottom - 36, cols = 5, step = (x2 - x1 - 10) / cols, x0 = x1 + 5 + (step - CELL) / 2, y0 = top + 18;
        int rows = Math.max(1, (foot - y0) / step), i = 0;
        Slot named = null;
        for (Slot s : Slot.ALL) {
            if (s.group().equals("Optik") || i >= rows * cols) continue;
            int x = x0 + i % cols * step, y = y0 + i / cols * step;
            i++;
            Box box = new Box(x, y, x + CELL, y + CELL);
            boolean trying = hovered != null && (only == null || only == s) && hovered.covers(s), over = box.contains(mx, my);
            String file = Packs.choice(s);
            PackFiles from = trying ? hovered : file == null ? null : pack(file);
            GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 6, from != null ? GuiRender.withAlpha(colAccent, trying ? 0x4D : 0x2B) : over ? 0x1CFFFFFF : 0x0CFFFFFF);
            thumb(ctx, from == null ? Thumbs.current(s) : Thumbs.of(s, from), s, x + 3, y + 3, CELL - 6, CELL - 6);
            if (over) named = s;
            spots.add(new Spot(box, () -> {
                showTab(List.of(TABS).indexOf(s.group()));
                pick(s);
            }, () -> Packs.choose(s, null)));
        }

        int y = bottom - 34;
        if (named != null) {
            GuiRender.roundedRect(ctx, x1 + 1, y - 2, x2 - 1, bottom - 1, 7, 0xF0101012);
            GuiRender.text(ctx, GuiRender.trimToWidth(named.label(), x2 - x1 - 14), x1 + 7, y + 3, colText);
            GuiRender.scaledText(ctx, "Rechtsklick: Original", x1 + 7, y + 16, 0.75f, colMuted);
            return;
        }
        int left = button(ctx, "Mischen", x2 - 6, y, false, mx, my, () -> {
            Packs.shuffle();
            toast("Neu gemischt");
        });
        if (Packs.canUndo()) button(ctx, "Zurück", left - 4, y, false, mx, my, Packs::undo);
        if (Packs.pending() && !Packs.applying()) button(ctx, "Jetzt anwenden", x2 - 6, y + 17, true, mx, my, () -> Packs.apply(line -> toast(line)));
    }

    /** Up to three things the pack changes, the best known ones first. */
    private static List<Slot> faces(PackFiles p) {
        List<Slot> faces = new ArrayList<>(3);
        for (String id : FACES) {
            Slot s = Slot.byId(id);
            if (faces.size() < 3 && s != null && p.covers(s)) faces.add(s);
        }
        for (Slot s : Slot.ALL) if (faces.size() < 3 && p.covers(s) && !s.preview().isEmpty() && !faces.contains(s)) faces.add(s);
        return faces;
    }

    private void nothing(GuiGraphics ctx, int x1, int x2, int mx, int my) {
        boolean none = Packs.all().isEmpty();
        String text = none ? "Noch keine Packs da" : "Kein Pack gefunden";
        int y = (top() + gridBottom()) / 2 - 12;
        GuiRender.text(ctx, text, (x1 + x2 - GuiRender.width(text)) / 2, y, colMuted);
        String more = "Packs von Modrinth laden";
        button(ctx, more, (x1 + x2 + GuiRender.width(more) + 14) / 2, y + 14, true, mx, my, () -> showTab(BROWSE));
    }

    /** Left the things of this tab, right how the packs draw the chosen one. */
    private void renderSlots(GuiGraphics ctx, int mx, int my) {
        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD, split = x1 + Mth.clamp(panelW() * 27 / 100, 86, 146);
        List<Slot> slots = slots(tab);
        listBox = new Box(x1, top(), split, gridBottom());
        float most = scrollLimit(slots.size() * ROW, listBox);
        listTarget = Mth.clamp(listTarget, 0, most);
        listScroll = Mth.clamp(listScroll, 0, most);
        ctx.enableScissor(listBox.x1, listBox.y1, listBox.x2, listBox.y2);
        for (int i = 0; i < slots.size(); i++) {
            int y = listBox.y1 + i * ROW - Math.round(listScroll);
            if (y + ROW < listBox.y1 || y > listBox.y2) continue;
            Slot s = slots.get(i);
            Box box = new Box(x1, y, split - (most > 0 ? 6 : 0), y + ROW - 2);
            boolean here = s == slot, hover = listBox.contains(mx, my) && box.contains(mx, my);
            if (here || hover) GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 6, here ? GuiRender.withAlpha(colAccent, 0x4D) : 0x12FFFFFF);
            String file = Packs.choice(s);
            PackFiles from = file == null ? null : pack(file);
            thumb(ctx, from == null ? Thumbs.current(s) : Thumbs.of(s, from), s, box.x1 + 4, box.y1 + 3, 18, 18);
            int textX = box.x1 + 28, room = box.x2 - textX - 4;
            GuiRender.text(ctx, GuiRender.trimToWidth(s.label(), room), textX, box.y1 + (file == null ? 8 : 4), here || hover ? colText : 0xFFCFC6CB);
            if (file != null) GuiRender.scaledText(ctx, GuiRender.trimToWidth(from == null ? PackFiles.title(file) : title(from), Math.round(room / 0.75f)), textX, box.y1 + 14, 0.75f, colAccent);
            spots.add(new Spot(clip(box, listBox), () -> pick(s), () -> Packs.choose(s, null)));
        }
        ctx.disableScissor();
        scrollBar(ctx, listBox, listScroll, most);

        String file = Packs.choice(slot);
        List<PackFiles> list = new ArrayList<>();
        if (search.toString().isBlank()) list.add(null);
        list.addAll(found(p -> p.covers(slot)));
        Slot s = slot;
        boolean look = panelW() >= 520;
        int right = look ? x2 - LOOK_W - 10 : x2;
        grid(ctx, split + 12, right, list.size(), TILE_W, mx, my, (i, b, hover) -> {
            PackFiles p = list.get(i);
            if (hover) hovered = p;
            boolean on = p == null ? file == null : p.name.equals(file);
            plate(ctx, b, p == null ? "Original" : title(p), on, hover);
            thumb(ctx, p == null ? Thumbs.current(s) : Thumbs.of(s, p), s, b.x1 + 8, b.y1 + 7, b.x2 - b.x1 - 16, 48);
            if (p != null) star(ctx, b, p, hover, mx, my);
            spots.add(new Spot(clip(b, gridBox), () -> Packs.choose(s, on ? null : p), null));
        });
        if (list.isEmpty()) nothing(ctx, split + 12, right, mx, my);
        if (look) renderLook(ctx, x2 - LOOK_W, x2, slot, mx, my);
    }

    /** A picture as large as fits into the space, or the slot's sign when there is none. */
    private void thumb(GuiGraphics ctx, Thumbs.Thumb t, Slot s, int x, int y, int w, int h) {
        if (t.id() == null) {
            int size = Math.min(16, h);
            GuiRender.icon(ctx, s == null ? "box" : s.id().equals("sounds") ? "volume_2" : s.id().equals("sky") ? "sun" : "image",
                    x + (w - size) / 2, y + (h - size) / 2, size, GuiRender.withAlpha(colMuted, 0x90));
            return;
        }
        float scale = Math.min(w / (float) t.w(), h / (float) t.h());
        int tw = Math.max(1, Math.round(t.w() * scale)), th = Math.max(1, Math.round(t.h() * scale));
        ctx.blit(RenderPipelines.GUI_TEXTURED, t.id(), x + (w - tw) / 2, y + (h - th) / 2, 0f, 0f, tw, th, t.w(), t.h(), t.w(), t.h());
    }

    /** The strip at the bottom: the saved sets, one click each. */
    private void renderSets(GuiGraphics ctx, int mx, int my) {
        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD, y = panelY() + panelH() - SETS_H + 7;
        ctx.fill(panelX(), panelY() + panelH() - SETS_H, panelX() + panelW() - 1, panelY() + panelH() - SETS_H + 1, 0x12FFFFFF);
        List<String> sets = Packs.sets();
        int right = x2;
        if (Packs.chosen() > 0) {
            right = button(ctx, "Alles Original", right, y, false, mx, my, Packs::clear) - 4;
            if (sets.size() < MAX_SETS && sets.stream().noneMatch(Packs::isActive)) right = button(ctx, "Als Set speichern", right, y, true, mx, my, () -> {
                naming = Packs.saveSet();
                name.setLength(0);
                toast("Gespeichert. Namen tippen, Enter");
            }) - 4;
        }
        GuiRender.heading(ctx, "Sets", x1, y + 3, 1f, colText);
        int x = x1 + 32;
        if (sets.isEmpty()) {
            GuiRender.text(ctx, GuiRender.trimToWidth("Speichere deine Mischung als Set", right - x - 6), x, y + 3, GuiRender.DIM);
            return;
        }
        int each = Math.max(24, (right - 6 - x) / sets.size() - 4);
        for (String set : sets) {
            boolean typing = set.equals(naming);
            String label = GuiRender.trimToWidth(typing ? name + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : " ") : set, each - 14);
            Box box = new Box(x, y, x + Math.min(each, Math.max(36, GuiRender.width(label) + 14)), y + 14);
            boolean hover = box.contains(mx, my);
            chip(ctx, box, label, typing || Packs.isActive(set), hover, colAccent);
            if (hover && !typing) {
                String hint = "Rechtsklick löscht";
                GuiRender.scaledText(ctx, hint, box.x1, y - 6, 0.75f, colMuted);
            }
            spots.add(new Spot(box, () -> Packs.loadSet(set), () -> {
                Packs.deleteSet(set);
                toast(set + " gelöscht");
            }));
            x = box.x2 + 4;
        }
    }

    private void renderBrowser(GuiGraphics ctx, int mx, int my) {
        String q = search.toString().trim();
        // Half a second after the last letter, so typing doesn't ask for every one of them.
        if (!q.equals(searched) && System.currentTimeMillis() - typedAt > 500) {
            searched = q;
            browseNote = "Sucht …";
            Modrinth.search(q).whenComplete((found, error) -> minecraft.execute(() -> {
                if (!q.equals(searched)) return;
                hits = found == null ? List.of() : found;
                browseNote = error != null ? "Modrinth ist gerade nicht erreichbar" : hits.isEmpty() ? "Nichts gefunden" : "";
                scroll = scrollTarget = 0;
            }));
        }

        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD, top = top() + 20, bottom = gridBottom();
        int chipX = x1;
        for (String[] quick : QUICK) {
            int wide = GuiRender.width(quick[0]) + 14;
            if (chipX + wide > x2) break;
            button(ctx, quick[0], chipX + wide, top(), q.equals(quick[1]), mx, my, () -> {
                search.setLength(0);
                search.append(quick[1]);
                typedAt = 0;
            });
            chipX += wide + 4;
        }
        int cols = x2 - x1 >= 380 ? 2 : 1, w = (x2 - x1 - 6 - (cols - 1) * GAP) / cols;
        gridBox = new Box(x1, top, x2, bottom);
        listBox = null;
        float most = scrollLimit((hits.size() + cols - 1) / cols * HIT, gridBox);
        scrollTarget = Mth.clamp(scrollTarget, 0, most);
        scroll = Mth.clamp(scroll, 0, most);
        ctx.enableScissor(x1, top, x2, bottom);
        for (int i = 0; i < hits.size(); i++) {
            int x = x1 + i % cols * (w + GAP), y = top + i / cols * HIT - Math.round(scroll);
            if (y + HIT < top || y > bottom) continue;
            Modrinth.Hit hit = hits.get(i);
            Box box = new Box(x, y, x + w, y + HIT - 4);
            boolean have = Packs.have(hit.id()), busy = loading.contains(hit.id()), hover = gridBox.contains(mx, my) && box.contains(mx, my);
            GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 7, GuiRender.tone(colAccent, hover ? 0.12f : 0.06f));
            thumb(ctx, Thumbs.icon(hit), null, box.x1 + 4, box.y1 + 4, 22, 22);
            PackFiles mine = have ? Packs.fromProject(hit.id()) : null;
            boolean used = mine != null && Slot.ALL.stream().anyMatch(part -> mine.name.equals(Packs.choice(part)));
            String state = busy ? "Lädt …" : used ? "Benutzt" : have ? "Benutzen" : "Laden";
            int stateX = box.x2 - GuiRender.width(state) - 8;
            GuiRender.text(ctx, state, stateX, box.y1 + 11, used ? COL_ON : busy ? colMuted : colAccent);
            GuiRender.text(ctx, GuiRender.trimToWidth(hit.title(), stateX - box.x1 - 40), box.x1 + 32, box.y1 + 6, colText);
            GuiRender.scaledText(ctx, GuiRender.trimToWidth(hit.author() + ", " + count(hit.downloads()) + " Downloads", Math.round((stateX - box.x1 - 40) / 0.8f)),
                    box.x1 + 32, box.y1 + 18, 0.8f, colMuted);
            if (!have && !busy) spots.add(new Spot(clip(box, gridBox), () -> load(hit), null));
            else if (mine != null && !used) spots.add(new Spot(clip(box, gridBox), () -> toast(Packs.chooseEverywhere(mine) == 0 ? "Ändert nichts, was man mischen kann" : hit.title() + " wird benutzt"), null));
        }
        ctx.disableScissor();
        scrollBar(ctx, gridBox, scroll, most);
        if (!browseNote.isEmpty()) GuiRender.text(ctx, browseNote, x1, top + 6, colMuted);
    }

    // ------------------------------------------------------------ community

    private List<Combos.Combo> combos = List.of();
    private java.util.Map<String, Modrinth.Hit> comboPacks = java.util.Map.of();
    private String comboNote = "", comboBusy;

    private void loadCombos() {
        if (combos.isEmpty()) comboNote = "Lädt …";
        Combos.list().whenComplete((found, error) -> {
            if (error != null) {
                minecraft.execute(() -> comboNote = "Die Community ist gerade nicht erreichbar");
                return;
            }
            Set<String> projects = new HashSet<>();
            for (Combos.Combo c : found) projects.addAll(c.projects());
            Modrinth.byIds(projects).whenComplete((packs, failed) -> minecraft.execute(() -> showCombos(found, packs == null ? java.util.Map.of() : packs)));
        });
    }

    /** Also for the world test, which has no server. */
    public void showCombos(List<Combos.Combo> found, java.util.Map<String, Modrinth.Hit> packs) {
        combos = found;
        comboPacks = packs;
        comboNote = found.isEmpty() ? "Noch keine Combos. Teil die erste!" : "";
    }

    /** The selection under its set's name. Only parts from Modrinth go along: nobody else could get the others. */
    private void shareCombo() {
        String set = Packs.sets().stream().filter(Packs::isActive).findFirst().orElse(null);
        java.util.Map<String, String> parts = Packs.projects();
        int own = Packs.chosen() - parts.size();
        if (Packs.chosen() == 0) toast("Such dir erst Teile aus");
        else if (set == null) toast("Speichere sie erst als Set, der Name kommt mit");
        else if (parts.isEmpty()) toast("Nur Packs von Modrinth kann man teilen");
        else if (comboBusy == null) {
            comboBusy = "";
            Combos.share(set, parts).whenComplete((done, error) -> minecraft.execute(() -> {
                comboBusy = null;
                toast(error != null ? reason(error) : own == 0 ? set + " ist geteilt" : set + " ist geteilt, ohne " + own + " Teile aus eigenen Packs");
                if (error == null) loadCombos();
            }));
        }
    }

    private void takeCombo(Combos.Combo combo) {
        if (comboBusy != null) return;
        comboBusy = combo.id();
        Thread t = new Thread(() -> {
            Throwable failed = null;
            try {
                Combos.take(combo, comboPacks);
            } catch (Exception e) {
                failed = e;
            }
            Throwable error = failed;
            minecraft.execute(() -> {
                comboBusy = null;
                if (error == null) Packs.take(combo);
                toast(error == null ? combo.name() + " ist drin" : reason(error));
                // Closed in the meantime: nothing else would put it into the game.
                if (error == null && minecraft.screen != this && Packs.pending()) Packs.apply(line -> CrystalClient.LOGGER.info("[Blossom] Packs: {}", line));
            });
        }, "Blossom Combo");
        t.setDaemon(true);
        t.start();
    }

    private String askedCombo;

    /** The first click only asks: a combo is gone for everyone. */
    private void deleteCombo(Combos.Combo c) {
        if (!c.id().equals(askedCombo) || System.currentTimeMillis() - toastAt > 2800) {
            askedCombo = c.id();
            toast("Nochmal Rechtsklick löscht " + c.name() + " für alle");
            return;
        }
        askedCombo = null;
        Combos.delete(c).whenComplete((done, error) -> minecraft.execute(() -> {
            toast(error == null ? c.name() + " gelöscht" : reason(error));
            if (error == null) loadCombos();
        }));
    }

    private static String reason(Throwable error) {
        while (error.getCause() != null) error = error.getCause();
        return String.valueOf(error.getMessage());
    }

    /** What others have mixed: a click takes it, packs and all. */
    private void renderShared(GuiGraphics ctx, int mx, int my) {
        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD, top = top() + 20, bottom = gridBottom();
        button(ctx, "Meine Mischung teilen", x2, top(), true, mx, my, this::shareCombo);
        GuiRender.text(ctx, GuiRender.trimToWidth("Alle sehen den Set-Namen und deinen Spielernamen", x2 - x1 - 140), x1, top() + 3, colMuted);

        String q = search.toString().trim().toLowerCase(Locale.ROOT);
        List<Combos.Combo> list = combos.stream().filter(c -> c.name().toLowerCase(Locale.ROOT).contains(q) || c.by().toLowerCase(Locale.ROOT).contains(q)).toList();
        int cols = x2 - x1 >= 380 ? 2 : 1, w = (x2 - x1 - 6 - (cols - 1) * GAP) / cols;
        gridBox = new Box(x1, top, x2, bottom);
        listBox = null;
        float most = scrollLimit((list.size() + cols - 1) / cols * HIT, gridBox);
        scrollTarget = Mth.clamp(scrollTarget, 0, most);
        scroll = Mth.clamp(scroll, 0, most);
        java.util.Map<String, String> now = Packs.projects();
        String self = minecraft.getUser().getName();
        ctx.enableScissor(x1, top, x2, bottom);
        for (int i = 0; i < list.size(); i++) {
            int x = x1 + i % cols * (w + GAP), y = top + i / cols * HIT - Math.round(scroll);
            if (y + HIT < top || y > bottom) continue;
            Combos.Combo c = list.get(i);
            Box box = new Box(x, y, x + w, y + HIT - 4);
            boolean on = c.parts().equals(now), busy = c.id().equals(comboBusy), hover = gridBox.contains(mx, my) && box.contains(mx, my), mine = c.by().equals(self);
            GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 7, GuiRender.tone(colAccent, on ? 0.14f : hover ? 0.12f : 0.06f));
            if (on) GuiRender.roundedOutline(ctx, box.x1, box.y1, box.x2, box.y2, 7, colAccent);
            // The pictures of its packs, up to three.
            int iconX = box.x1 + 4;
            for (String project : c.projects()) {
                Modrinth.Hit hit = comboPacks.get(project);
                if (hit == null || iconX > box.x1 + 60) continue;
                thumb(ctx, Thumbs.icon(hit), null, iconX, box.y1 + 4, 22, 22);
                iconX += 25;
            }
            String state = busy ? "Lädt …" : on ? "Aktiv" : "Nehmen";
            int textX = iconX + 4, stateX = box.x2 - GuiRender.width(state) - 8, packs = c.projects().size();
            GuiRender.text(ctx, state, stateX, box.y1 + 11, on ? COL_ON : busy ? colMuted : colAccent);
            GuiRender.text(ctx, GuiRender.trimToWidth(c.name(), stateX - textX - 6), textX, box.y1 + 6, colText);
            String below = hover && mine ? "Von dir, Rechtsklick löscht" : "von " + c.by() + ", " + c.parts().size() + (c.parts().size() == 1 ? " Teil aus " : " Teile aus ") + packs + (packs == 1 ? " Pack" : " Packs");
            GuiRender.scaledText(ctx, GuiRender.trimToWidth(below, Math.round((stateX - textX - 6) / 0.8f)), textX, box.y1 + 18, 0.8f, colMuted);
            // The server lets the team take down any of them.
            spots.add(new Spot(clip(box, gridBox), on ? null : () -> takeCombo(c), () -> deleteCombo(c)));
        }
        ctx.disableScissor();
        scrollBar(ctx, gridBox, scroll, most);
        String note = !comboNote.isEmpty() ? comboNote : list.isEmpty() ? "Nichts gefunden" : "";
        if (!note.isEmpty()) GuiRender.text(ctx, note, x1, top + 6, colMuted);
    }

    private void load(Modrinth.Hit hit) {
        loading.add(hit.id());
        Packs.add(hit).whenComplete((file, error) -> minecraft.execute(() -> {
            loading.remove(hit.id());
            Throwable cause = error == null ? null : error.getCause() == null ? error : error.getCause();
            toast(cause == null ? hit.title() + " geladen" : String.valueOf(cause.getMessage()));
        }));
    }

    private static String count(long n) {
        return n >= 1_000_000 ? String.format(Locale.GERMANY, "%.1f Mio.", n / 1e6) : n >= 1000 ? n / 1000 + " Tsd." : String.valueOf(n);
    }

    private static float scrollLimit(int content, Box box) { return Math.max(0, content - (box.y2 - box.y1)); }

    private static void scrollBar(GuiGraphics ctx, Box box, float at, float most) {
        if (most <= 0) return;
        int view = box.y2 - box.y1, thumb = Math.max(18, Math.round(view * view / (view + most)));
        int y = box.y1 + Math.round((view - thumb) * at / most);
        GuiRender.pill(ctx, box.x2 - 3, y, box.x2, y + thumb, 0x33FFFFFF);
    }

    /** The part of a tile that can be seen, so that nothing hidden is clicked. */
    private static Box clip(Box box, Box view) {
        return new Box(box.x1, Math.max(box.y1, view.y1), box.x2, Math.min(box.y2, view.y2));
    }

    // ------------------------------------------------------------ input

    private void finishName() {
        if (naming == null) return;
        String typed = name.toString().trim();
        if (!typed.isEmpty() && !Packs.renameSet(naming, typed)) toast("Den Namen gibt es schon");
        naming = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double[] p = toPanel(click.x(), click.y());
        double mx = p[0], my = p[1];
        if (closeBox == null) return true; // not drawn yet
        finishName();
        if (closeBox.contains(mx, my) || !insideWindow(mx, my)) {
            onClose();
            return true;
        }
        if (clickRail(mx, my)) return true;
        searchFocused = searchBox.contains(mx, my);
        if (searchFocused) return true;
        for (int i = 0; i < tabBoxes.size(); i++) if (tabBoxes.get(i).contains(mx, my)) { showTab(i); return true; }
        for (Spot s : List.copyOf(spots)) {
            if (!s.box().contains(mx, my)) continue;
            Runnable action = click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? s.rightClick() : s.click();
            if (action != null) action.run();
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        double[] p = toPanel(mouseX, mouseY);
        if (gridBox != null && gridBox.contains(p[0], p[1])) scrollTarget -= (float) vertical * 30f;
        else if (listBox != null && listBox.contains(p[0], p[1])) listTarget -= (float) vertical * 30f;
        else return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
        return true;
    }

    private void searchChanged() {
        typedAt = System.currentTimeMillis();
        if (tab != BROWSE) scroll = scrollTarget = 0;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        char chr = (char) input.codepoint();
        if (!input.isAllowedChatCharacter() || chr < 32) return super.charTyped(input);
        if (naming != null) {
            if (name.length() < MAX_NAME) name.append(chr);
            return true;
        }
        if (!searchFocused && chr == ' ') return super.charTyped(input);
        // Typing anywhere starts a search, no click on the field needed.
        searchFocused = true;
        if (search.length() < 32) search.append(chr);
        searchChanged();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        boolean back = key == GLFW.GLFW_KEY_BACKSPACE, done = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER;
        if (naming != null) {
            if (back && name.length() > 0) name.deleteCharAt(name.length() - 1);
            else if (done) finishName();
            return true;
        }
        if (searchFocused) {
            if (back && search.length() > 0) {
                search.deleteCharAt(search.length() - 1);
                searchChanged();
            } else if (done) searchFocused = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (key == GLFW.GLFW_KEY_LEFT) { showTab(tab - 1); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT) { showTab(tab + 1); return true; }
        return super.keyPressed(input);
    }
}
