package dev.crystal.client.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.emote.Emote;
import dev.crystal.client.emote.EmotePlayer;
import dev.crystal.client.util.CrystalPaths;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
 * shows the first eight. The mouse wheel turns to the pages with all the others.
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
    private long openedAt, lastFrame = System.currentTimeMillis();
    private final int firstPage;
    /** How far each emote is lit, 0 to 1. */
    private final float[] lit = new float[MAX];

    public EmoteWheelScreen(boolean turnCamera) {
        this(turnCamera, -1);
    }

    public EmoteWheelScreen(boolean turnCamera, int holdKey) {
        super(Component.literal("Emotes"));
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

    private int pages() { return 1 + (all.size() - firstPage + MAX - 1) / MAX; }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0 || pages() < 2) return false;
        page = Math.floorMod(page + (vertical < 0 ? 1 : -1), pages());
        int from = page == 0 ? 0 : firstPage + (page - 1) * MAX, to = page == 0 ? firstPage : Math.min(all.size(), from + MAX);
        emotes = all.subList(from, to).toArray(new Emote[0]);
        java.util.Arrays.fill(lit, 0f);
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
        double dx = mouseX - width / 2.0, dy = mouseY - height / 2.0 + 5;
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) return -1;
        double angle = Math.atan2(dy / 0.85, dx / 1.25) + Math.PI / 2;
        double step = 2 * Math.PI / emotes.length;
        return Math.floorMod((int) Math.round(angle / step), emotes.length);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // Hold-to-use: letting go of the key plays what the mouse points at.
        if (holdKey > 0 && minecraft != null && System.currentTimeMillis() - openedAt > 80
                && !InputConstants.isKeyDown(minecraft.getWindow(), holdKey)) {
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
            boolean on = diff < Math.PI / emotes.length;
            GuiRender.circle(ctx, x, y, on ? 2 : 1, on ? (accent | 0xFF000000) : GuiRender.withAlpha(GuiRender.blend(0xFFFFFFFF, accent, 0.4f), 0x60));
        }
        float seconds = (now - openedAt) / 1000f;
        int my = cy - 5;
        GuiRender.circle(ctx, cx, my, MIDDLE, 0xE60C050A);
        GuiRender.roundedOutline(ctx, cx - MIDDLE, my - MIDDLE, cx + MIDDLE, my + MIDDLE, MIDDLE, GuiRender.withAlpha(accent, hovered < 0 ? 0x40 : 0xC0));
        if (hovered < 0) GuiRender.blossomMark(ctx, cx, my, 28f, accent | 0xFF000000);
        else figure(ctx, emotes[hovered], seconds, cx, my, 1.55f, accent | 0xFF000000, 1f);

        for (int i = 0; i < emotes.length; i++) {
            lit[i] = GuiRender.approach(lit[i], i == hovered ? 1f : 0f, dt, 20f);
            int[] c = centreOf(i);
            int x = cx + Math.round((c[0] - cx) * open), y = cy + Math.round((c[1] - cy) * open);
            int r = DISC + Math.round(2 * lit[i]);
            GuiRender.circle(ctx, x, y, r, GuiRender.blend(0xE60C050A, 0xF03A1229, lit[i]));
            GuiRender.roundedOutline(ctx, x - r, y - r, x + r, y + r, r, lit[i] > 0.5f ? accent | 0xFF000000 : 0x38FFFFFF);
            // Each a little later than the one before, so they don't all move as one.
            figure(ctx, emotes[i], seconds + i * 0.37f, x, y, 0.98f + 0.1f * lit[i], accent | 0xFF000000, 0.72f + 0.28f * lit[i]);
            String name = GuiRender.trimToWidth(emotes[i].label(), 84);
            int w = GuiRender.width(name), ny = y + r + 2;
            GuiRender.pill(ctx, x - w / 2 - 6, ny - 1, x + w / 2 + 6, ny + 11, i == hovered ? accent | 0xFF000000 : 0xB00C050A);
            GuiRender.text(ctx, name, x - w / 2, ny + 1, i == hovered ? GuiRender.onAccent(accent) : GuiRender.INK);
        }
        String footer = holdKey > 0 ? "Loslassen spielt ab" : "Klicken spielt ab";
        footer += "  ·  Mausrad: Seite " + (page + 1) + " von " + pages();
        int fw = GuiRender.width(footer), fy = Math.min(height - 12, cy + RADIUS + 28);
        GuiRender.pill(ctx, cx - fw / 2 - 9, fy - 5, cx + fw / 2 + 9, fy + 12, 0xBD0C050A);
        GuiRender.text(ctx, footer, cx - fw / 2, fy, 0xFFD9CCD3);
    }

    /** The emote as a small blocky figure around (cx, cy): the shirt in the accent colour, what is further back darker. */
    private static void figure(GuiGraphics ctx, Emote emote, float seconds, int cx, int cy, float scale, int shirt, float light) {
        float[][] strokes = emote.strokes(seconds);
        Integer[] order = {0, 1, 2, 3, 4, 5};
        java.util.Arrays.sort(order, (a, b) -> Float.compare(strokes[b][4], strokes[a][4]));
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        ctx.pose().scale(scale, scale);
        for (int i : order) {
            float[] s = strokes[i];
            float dx = s[2] - s[0], dy = s[3] - s[1];
            int half = i < 2 ? 4 : 2, long_ = Math.max(i == 1 ? 7 : 4, Math.round((float) Math.sqrt(dx * dx + dy * dy)));
            int color = i == 0 ? shirt : i == 1 ? 0xFFF7DCC8 : i < 4 ? 0xFFF0C7AE : 0xFF6B5A86;
            float shade = light * (1f - Math.max(0f, Math.min(0.3f, s[4] * 0.04f)));
            ctx.pose().pushMatrix();
            ctx.pose().translate(s[0], s[1] - 8f);
            GuiRender.rotate(ctx, (float) Math.atan2(-dx, dy));
            ctx.fill(-half, 0, half, long_, GuiRender.blend(0xFF0C050A, color, shade));
            ctx.pose().popMatrix();
        }
        ctx.pose().popMatrix();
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
        return super.keyPressed(input);
    }
}
