package dev.crystal.client.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.emote.Emote;
import dev.crystal.client.emote.EmotePlayer;
import dev.crystal.client.util.CrystalPaths;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Emote wheel: the emotes in a ring around the screen centre. Hold the emote
 * key, point the mouse towards an emote and let go to play it; a click works
 * too. A small figure shows what each one looks like. The game keeps running
 * behind it.
 *
 * Which emotes are on the wheel, and in which order, is chosen on the
 * launcher's Emotes tab (cosmetics/emote-wheel.json); without that file it
 * shows the first eight. The mouse wheel turns to the pages with all the others,
 * and typing looks for one by name; the emote key can be let go of then.
 */
public class EmoteWheelScreen extends Screen {

    private static final int RADIUS = 92;
    /** The mouse has to be this far from the centre before anything is selected. */
    private static final int DEAD_ZONE = 22;
    /** Radius of the picture of one emote, and of the large one in the middle. */
    private static final int DISC = 23, MIDDLE = 35;
    private static final int MAX = 8;

    private final boolean turnCamera;
    /** The key that opened the wheel; letting go of it plays the pointed-at emote. -1 when opened otherwise. */
    private final int holdKey;
    private final int accent;
    private final List<Emote> all;
    private Emote[] emotes;
    private int page;
    /** What was typed, and the emotes it fits. While there is any, letting go of the key does nothing. */
    private final StringBuilder search = new StringBuilder();
    private List<Emote> found = List.of();
    private long openedAt, lastFrame = System.currentTimeMillis();
    private final int firstPage;
    /** How far each emote is lit, 0 to 1. */
    private final float[] lit = new float[MAX];

    public EmoteWheelScreen(boolean turnCamera) {
        this(turnCamera, -1);
    }

    public EmoteWheelScreen(boolean turnCamera, int holdKey) {
        super(dev.crystal.client.util.Lang.literal("Emotes"));
        this.turnCamera = turnCamera;
        this.holdKey = holdKey;
        this.accent = CrystalClient.getInstance().getThemeManager().getAccent();
        List<Emote> list = new ArrayList<>(List.of(wheel()));
        // The own choice stays a page of its own; the rest starts on the next one.
        this.emotes = list.toArray(new Emote[0]);
        this.firstPage = list.size();
        for (Emote e : Emote.values()) if (!list.contains(e)) list.add(e);
        this.all = list;
    }

    /** The emotes from emote-wheel.json, or the first eight when it is missing or empty. */
    static Emote[] wheel() {
        List<Emote> list = new ArrayList<>();
        try {
            Path file = CrystalPaths.root().resolve("cosmetics").resolve("emote-wheel.json");
            if (Files.exists(file)) {
                for (JsonElement e : JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("emotes")) {
                    Emote emote = Emote.byName(e.getAsString());
                    if (emote != null && !list.contains(emote) && list.size() < MAX) list.add(emote);
                }
            }
        } catch (Exception ignored) {
            // A broken file just means the default wheel.
        }
        if (list.isEmpty()) for (Emote e : Emote.values()) if (list.size() < MAX) list.add(e);
        return list.toArray(new Emote[0]);
    }

    private int pages() {
        return searching() ? Math.max(1, (found.size() + MAX - 1) / MAX) : 1 + (all.size() - firstPage + MAX - 1) / MAX;
    }

    private boolean searching() { return !search.isEmpty(); }

    private void showPage(int to) {
        page = to;
        List<Emote> from = searching() ? found : all;
        int start = searching() ? page * MAX : page == 0 ? 0 : firstPage + (page - 1) * MAX;
        int end = !searching() && page == 0 ? firstPage : Math.min(from.size(), start + MAX);
        emotes = from.subList(start, end).toArray(new Emote[0]);
        java.util.Arrays.fill(lit, 0f);
    }

    /** Looks for the typed words in the name, in the chosen language and in German; names that start with it come first. */
    private void look() {
        String[] words = search.toString().toLowerCase(java.util.Locale.ROOT).trim().split("\\s+");
        List<Emote> starts = new ArrayList<>(), rest = new ArrayList<>();
        for (Emote e : all) {
            String name = dev.crystal.client.util.Lang.t(e.label()).toLowerCase(java.util.Locale.ROOT);
            String both = name + " " + e.label().toLowerCase(java.util.Locale.ROOT);
            if (!java.util.Arrays.stream(words).allMatch(both::contains)) continue;
            (name.startsWith(words[0]) ? starts : rest).add(e);
        }
        starts.addAll(rest);
        found = starts;
        showPage(0);
    }

    /** Points at one without a mouse. For the test run. */
    public void point(int i) { pointed = i; }
    private int pointed = -1;
    /** The newest ones. For the test run. */
    public void lastPage() { search.setLength(0); showPage(pages() - 1); }

    /** Types {@code text} and returns how many emotes fit. For the test run. */
    public int find(String text) {
        search.setLength(0);
        search.append(text);
        look();
        return found.size();
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        char chr = (char) input.codepoint();
        if (!input.isAllowedChatCharacter() || chr < 32 || !searching() && chr == ' ') return super.charTyped(input);
        // The held emote key repeats its own letter; that is no search yet.
        if (!searching() && holdKey > 0 && Character.toUpperCase(chr) == holdKey) return true;
        if (search.length() < 24) search.append(chr);
        look();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0 || pages() < 2) return false;
        showPage(Math.floorMod(page + (vertical < 0 ? 1 : -1), pages()));
        return true;
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x73050506);
    }

    /** Centre of emote i's box, the first one at the top, going clockwise. */
    private int[] centreOf(int i) {
        double angle = -Math.PI / 2 + i * 2 * Math.PI / emotes.length;
        return new int[]{width / 2 + (int) Math.round(Math.cos(angle) * RADIUS * 1.25), height / 2 + (int) Math.round(Math.sin(angle) * RADIUS * 0.85) - 5};
    }

    /** The emote the mouse points at, or -1 while it is near the centre. */
    private int selected(double mouseX, double mouseY) {
        if (emotes.length == 0) return -1;
        if (pointed >= 0) return Math.min(pointed, emotes.length - 1);
        double dx = mouseX - width / 2.0, dy = mouseY - height / 2.0 + 5;
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) return -1;
        double angle = Math.atan2(dy / 0.85, dx / 1.25) + Math.PI / 2;
        double step = 2 * Math.PI / emotes.length;
        return Math.floorMod((int) Math.round(angle / step), emotes.length);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // Hold-to-use: letting go of the key plays what the mouse points at.
        if (holdKey > 0 && !searching() && minecraft != null && System.currentTimeMillis() - openedAt > 80
                && !dev.crystal.client.util.Keys.down(minecraft, holdKey)) {
            int i = selected(mouseX, mouseY);
            onClose();
            if (i >= 0) EmotePlayer.play(emotes[i], turnCamera);
            return;
        }
        super.render(ctx, mouseX, mouseY, delta);
        int hovered = selected(mouseX, mouseY);
        int cx = width / 2, cy = height / 2;

        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        // Everything opens outwards from the middle.
        float open = GuiRender.spring((now - openedAt) / 260f);

        // The ring itself: a dotted track, lit towards the pointed-at emote.
        int dots = 40;
        double pointAt = hovered < 0 ? Double.NaN : -Math.PI / 2 + hovered * 2 * Math.PI / emotes.length;
        for (int d = 0; d < dots; d++) {
            double a = d * 2 * Math.PI / dots;
            int x = cx + (int) Math.round(Math.cos(a) * 42 * open), y = cy - 5 + (int) Math.round(Math.sin(a) * 42 * open);
            double diff = Double.isNaN(pointAt) ? Math.PI : Math.abs(Math.atan2(Math.sin(a - pointAt), Math.cos(a - pointAt)));
            boolean on = hovered >= 0 && diff < Math.PI / emotes.length;
            GuiRender.circle(ctx, x, y, on ? 2 : 1, on ? (accent | 0xFF000000) : GuiRender.withAlpha(GuiRender.blend(0xFFFFFFFF, accent, 0.4f), 0x60));
        }
        float seconds = (now - openedAt) / 1000f;
        int my = cy - 5;
        GuiRender.circle(ctx, cx, my, MIDDLE, 0xE60C050A);
        GuiRender.roundedOutline(ctx, cx - MIDDLE, my - MIDDLE, cx + MIDDLE, my + MIDDLE, MIDDLE, GuiRender.withAlpha(accent, hovered < 0 ? 0x40 : 0xC0));
        if (hovered < 0) GuiRender.blossomMark(ctx, cx, my, 28f, accent | 0xFF000000);
        // You yourself, with skin and cosmetics, doing it.
        else if (minecraft != null && minecraft.player != null) CosmeticsScreen.renderPlayer(ctx, minecraft.player, 0f, 0f, cx - MIDDLE, my - MIDDLE, cx + MIDDLE, my + MIDDLE, 25);
        EmotePlayer.preview(hovered < 0 ? null : emotes[hovered]);

        for (int i = 0; i < emotes.length; i++) {
            lit[i] = GuiRender.approach(lit[i], i == hovered ? 1f : 0f, dt, 20f);
            int[] c = centreOf(i);
            int x = cx + Math.round((c[0] - cx) * open), y = cy + Math.round((c[1] - cy) * open);
            int r = DISC + Math.round(2 * lit[i]);
            GuiRender.circle(ctx, x, y, r, GuiRender.blend(0xE60C050A, 0xF03A1229, lit[i]));
            GuiRender.roundedOutline(ctx, x - r, y - r, x + r, y + r, r, lit[i] > 0.5f ? accent | 0xFF000000 : 0x38FFFFFF);
            // Each a little later than the one before, so they don't all move as one.
            figure(ctx, emotes[i], seconds + i * 0.37f, x, y, 0.98f + 0.1f * lit[i], 0.72f + 0.28f * lit[i]);
            String name = GuiRender.trimToWidth(emotes[i].label(), 84);
            int w = GuiRender.width(name), ny = y + r + 2;
            GuiRender.pill(ctx, x - w / 2 - 6, ny - 1, x + w / 2 + 6, ny + 11, i == hovered ? accent | 0xFF000000 : 0xB00C050A);
            GuiRender.text(ctx, name, x - w / 2, ny + 1, i == hovered ? GuiRender.onAccent(accent) : GuiRender.INK);
        }
        if (searching()) {
            String typed = search + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
            int sw = Math.max(110, GuiRender.width(search + "_") + 24), sy = Math.max(6, cy - RADIUS - 44);
            GuiRender.pill(ctx, cx - sw / 2, sy, cx + sw / 2, sy + 18, 0xE60C050A);
            GuiRender.roundedOutline(ctx, cx - sw / 2, sy, cx + sw / 2, sy + 18, 9, GuiRender.withAlpha(accent, 0xC0));
            GuiRender.text(ctx, Component.literal(typed), cx - sw / 2 + 12, sy + 5, GuiRender.INK);
        }
        String footer = found.isEmpty() && searching() ? "Kein Emote gefunden"
                : searching() ? "Eingabe spielt ab" : holdKey > 0 ? "Loslassen spielt ab" : "Klicken spielt ab";
        footer = dev.crystal.client.util.Lang.t(footer);
        if (hovered >= 0 && emotes[hovered].moves()) footer = dev.crystal.client.util.Lang.t("Geht auch beim Laufen") + "  ·  " + footer;
        if (!searching()) footer += "  ·  " + dev.crystal.client.util.Lang.t("Tippen sucht");
        if (pages() > 1) footer += "  ·  " + dev.crystal.client.util.Lang.t("Mausrad: Seite " + (page + 1) + " von " + pages());
        int fw = GuiRender.width(footer), fy = Math.min(height - 12, cy + RADIUS + 28);
        GuiRender.pill(ctx, cx - fw / 2 - 9, fy - 5, cx + fw / 2 + 9, fy + 12, 0xBD0C050A);
        GuiRender.text(ctx, footer, cx - fw / 2, fy, 0xFFD9CCD3);
    }

    /** Where the front of each part is on a skin, in the order of the strokes: u, v, width, height, then u and v of the layer over it. */
    private static final int[][] FRONTS = {{20, 20, 8, 12, 20, 36}, {8, 8, 8, 8, 40, 8}, {44, 20, 4, 12, 44, 36}, {36, 52, 4, 12, 52, 52}, {4, 20, 4, 12, 4, 36}, {20, 52, 4, 12, 4, 52}};

    /** The emote as a small flat figure around (cx, cy) in your own skin; what is further back is darker. */
    private void figure(GuiGraphics ctx, Emote emote, float seconds, int cx, int cy, float scale, float light) {
        if (minecraft == null || minecraft.player == null) return;
        var skin = minecraft.player.getSkin();
        var texture = dev.crystal.client.compat.SkinCompat.bodyTexture(skin);
        boolean slim = skin.model().toString().toLowerCase(java.util.Locale.ROOT).contains("slim");
        float[][] strokes = emote.strokes(seconds);
        Integer[] order = {0, 1, 2, 3, 4, 5};
        java.util.Arrays.sort(order, (a, b) -> Float.compare(strokes[b][4], strokes[a][4]));
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        ctx.pose().scale(scale, scale);
        for (int i : order) {
            float[] s = strokes[i];
            float dx = s[2] - s[0], dy = s[3] - s[1];
            int[] part = FRONTS[i];
            // An arm of a slim skin is a pixel narrower. The head stands on its stroke, everything else hangs from it.
            int wide = part[2] - (slim && (i == 2 || i == 3) ? 1 : 0), long_ = Math.max(i == 1 ? 7 : 4, Math.round((float) Math.sqrt(dx * dx + dy * dy)));
            int shade = Math.round(255 * light * (1f - Math.max(0f, Math.min(0.3f, s[4] * 0.04f)))), color = 0xFF000000 | shade << 16 | shade << 8 | shade;
            ctx.pose().pushMatrix();
            ctx.pose().translate(s[0], s[1] - 8f);
            GuiRender.rotate(ctx, (float) Math.atan2(-dx, dy) + (i == 1 ? (float) Math.PI : 0f));
            for (int layer = 0; layer < 2; layer++) {
                int u = part[layer * 4], v = part[1 + layer * 4];
                ctx.blit(RenderPipelines.GUI_TEXTURED, texture, -part[2] / 2, i == 1 ? -long_ : 0, u, v, wide, long_, wide, part[3], 64, 64, color);
            }
            ctx.pose().popMatrix();
        }
        ctx.pose().popMatrix();
    }

    @Override
    public void removed() {
        EmotePlayer.preview(null);
        super.removed();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        int i = selected(click.x(), click.y());
        if (i < 0) return super.mouseClicked(click, doubled);
        onClose();
        EmotePlayer.play(emotes[i], turnCamera);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (searching() && input.key() == GLFW.GLFW_KEY_BACKSPACE) {
            search.setLength(search.length() - 1);
            if (searching()) look();
            else if (holdKey > 0 && minecraft != null && !dev.crystal.client.util.Keys.down(minecraft, holdKey)) onClose();
            else showPage(0);
            return true;
        }
        if (searching() && (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            if (emotes.length == 0) return true;
            Emote first = emotes[0];
            onClose();
            EmotePlayer.play(first, turnCamera);
            return true;
        }
        return super.keyPressed(input);
    }
}
