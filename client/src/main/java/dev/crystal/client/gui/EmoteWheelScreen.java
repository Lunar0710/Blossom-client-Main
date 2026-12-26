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
 * too. The game keeps running behind it.
 *
 * Which emotes are on the wheel, and in which order, is chosen on the
 * launcher's Emotes tab (cosmetics/emote-wheel.json); without that file it
 * shows the first eight. The mouse wheel turns to the pages with all the others.
 */
public class EmoteWheelScreen extends Screen {

    private static final int RADIUS = 92;
    /** The mouse has to be this far from the centre before anything is selected. */
    private static final int DEAD_ZONE = 22;
    private static final int BOX_W = 82, BOX_H = 22;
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
        return new int[]{width / 2 + (int) Math.round(Math.cos(angle) * RADIUS * 1.25), height / 2 + (int) Math.round(Math.sin(angle) * RADIUS * 0.85)};
    }

    /** The emote the mouse points at, or -1 while it is near the centre. */
    private int selected(double mouseX, double mouseY) {
        double dx = mouseX - width / 2.0, dy = mouseY - height / 2.0;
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
        int dots = 48;
        double pointAt = hovered < 0 ? Double.NaN : -Math.PI / 2 + hovered * 2 * Math.PI / emotes.length;
        for (int d = 0; d < dots; d++) {
            double a = d * 2 * Math.PI / dots;
            int x = cx + (int) Math.round(Math.cos(a) * 46 * open), y = cy + (int) Math.round(Math.sin(a) * 46 * open);
            double diff = Double.isNaN(pointAt) ? Math.PI : Math.abs(Math.atan2(Math.sin(a - pointAt), Math.cos(a - pointAt)));
            boolean on = diff < Math.PI / emotes.length;
            GuiRender.circle(ctx, x, y, on ? 2 : 1, on ? (accent | 0xFF000000) : GuiRender.withAlpha(GuiRender.blend(0xFFFFFFFF, accent, 0.4f), 0x60));
        }
        GuiRender.circle(ctx, cx, cy, 32, 0xE60C050A);
        GuiRender.roundedOutline(ctx, cx - 32, cy - 32, cx + 32, cy + 32, 32, GuiRender.withAlpha(accent, hovered < 0 ? 0x40 : 0xC0));
        if (hovered < 0) {
            GuiRender.blossomMark(ctx, cx, cy, 26f, accent | 0xFF000000);
        } else {
            PanelScreen.drawIcon(ctx, PanelScreen.ICON_PERSON, cx - 12, cy - 23, accent | 0xFF000000, 3);
            String name = GuiRender.trimToWidth(emotes[hovered].label(), 58);
            GuiRender.text(ctx, name, cx - GuiRender.width(name) / 2, cy + 8, GuiRender.INK);
        }

        for (int i = 0; i < emotes.length; i++) {
            lit[i] = GuiRender.approach(lit[i], i == hovered ? 1f : 0f, dt, 20f);
            int[] c = centreOf(i);
            int x = cx + Math.round((c[0] - cx) * open), y = cy + Math.round((c[1] - cy) * open);
            GuiRender.menuPill(ctx, x - BOX_W / 2, y - BOX_H / 2, BOX_W, BOX_H, Component.literal(emotes[i].label()), i == hovered, false, lit[i], open, accent | 0xFF000000);
        }
        String footer = holdKey > 0 ? "Loslassen spielt ab" : "Klicken spielt ab";
        footer += "  ·  Mausrad: Seite " + (page + 1) + " von " + pages();
        int fw = GuiRender.width(footer), fy = cy + RADIUS + 14;
        GuiRender.pill(ctx, cx - fw / 2 - 9, fy - 5, cx + fw / 2 + 9, fy + 12, 0xBD0C050A);
        GuiRender.text(ctx, footer, cx - fw / 2, fy, 0xFFD9CCD3);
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
