package dev.crystal.client.gui;

import com.google.gson.JsonElement;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.config.Looks;
import dev.crystal.client.emote.Emote;
import dev.crystal.client.emote.EmotePlayer;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.misc.CrystalMenu;
import dev.crystal.client.module.misc.TimeChanger;
import dev.crystal.client.util.CameraView;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The photo mode: the camera circles the player (and only the player: like the
 * game's own third person it stops at walls, so it shows nothing one couldn't
 * see anyway), the HUD is gone, and pose, look, time of day and format are
 * chosen on a card at the side. What was changed for the photo is put back
 * when it closes.
 */
public class PhotoScreen extends Screen implements CameraView {

    private static final int CARD = 168, ROW = 24;
    /** Name, and width by height; 0 for the whole window. */
    private record Format(String name, float ratio) {}
    private static final List<Format> FORMATS = List.of(new Format("Ganzes Bild", 0f), new Format("Handy 9:16", 9 / 16f), new Format("Quadrat", 1f), new Format("Breit 21:9", 21 / 9f));

    private final int accent = CrystalClient.getInstance().getThemeManager().getAccent();
    private float yaw, pitch, distance = 4f, fov = 70f, hour = 12f, moment = 0.5f;
    private int format, pose = -1, look = -1;
    private boolean thirds, frozen;
    private final CameraType before;
    private final String lookBefore;
    /** A look was on already: the place before the first one then takes it off instead of leaving things as they are. */
    private final boolean hadLook;
    private boolean lookChanged, timeChanged;
    private final TimeChanger time = CrystalClient.getInstance().getModuleManager().get(TimeChanger.class);
    private final boolean timeOn;
    private final Map<Setting<?>, JsonElement> timeBefore = new LinkedHashMap<>();
    private final List<Looks.Look> looks = new ArrayList<>();

    /** Frames until the picture is taken, with nothing of the card in it any more; -1 for none. */
    private int countdown = -1;
    private long flashAt;

    private record Spot(int x1, int y1, int x2, int y2, Consumer<Double> press, boolean drags) {
        boolean contains(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
    }
    private final List<Spot> spots = new ArrayList<>();
    private Spot held;
    private boolean turning;

    public PhotoScreen() {
        super(dev.crystal.client.util.Lang.literal("Fotomodus"));
        Minecraft mc = Minecraft.getInstance();
        before = mc.options.getCameraType();
        // In front of the player: that is the side one takes pictures of.
        yaw = mc.player.getYRot() + 160f;
        pitch = 8f;
        fov = mc.options.fov().get();
        hour = ((mc.level.getDayTime() % 24000L) / 1000f + 6f) % 24f;
        timeOn = time != null && time.isSwitchedOn();
        if (time != null) for (Setting<?> s : time.settings()) timeBefore.put(s, s.toJson());
        Looks.open();
        lookBefore = Looks.active();
        looks.addAll(Looks.ready());
        looks.addAll(Looks.own());
        for (int i = 0; i < looks.size(); i++) if (looks.get(i).name().equals(lookBefore)) look = i;
        hadLook = look >= 0;
    }

    @Override public float yaw() { return yaw; }
    @Override public float pitch() { return pitch; }
    @Override public float distance() { return distance; }
    @Override public float fov() { return fov; }

    @Override
    protected void init() {
        CameraView.set(this);
        minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    @Override
    public void removed() {
        CameraView.set(null);
        minecraft.options.setCameraType(before);
        EmotePlayer.preview(null);
        if (lookChanged) {
            Looks.off();
            for (Looks.Look l : looks) if (l.name().equals(lookBefore)) Looks.apply(l);
        }
        if (timeChanged && time != null) {
            timeBefore.forEach(Setting::fromJson);
            time.setEnabled(timeOn);
        }
        if (lookChanged || timeChanged) CrystalClient.getInstance().getConfigManager().save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // The world is the picture.
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (countdown >= 0) {
            if (countdown-- == 0) shoot();
            return;
        }
        frame(ctx);

        float scale = CrystalMenu.uiScale();
        int w = Math.round(width / scale), h = Math.round(height / scale);
        double mx = mouseX / scale, my = mouseY / scale;
        ctx.pose().pushMatrix();
        ctx.pose().scale(scale, scale);
        spots.clear();
        boolean posing = pose >= 0;
        int rows = 6 + (posing ? 1 : 0), cardH = 30 + rows * ROW + 46;
        int x1 = w - CARD - 12, y1 = Math.max(6, (h - cardH) / 2), x2 = x1 + CARD;
        PanelScreen.surface(ctx, x1, y1, x2, y1 + cardH, 12, accent);
        GuiRender.heading(ctx, "Fotomodus", x1 + 12, y1 + 10, 1.2f, GuiRender.INK);
        int y = y1 + 28;
        y = slider(ctx, "Abstand", String.format(java.util.Locale.GERMANY, "%.1f Blöcke", distance), x1, y, (distance - 1f) / 7f, f -> distance = 1f + f * 7f);
        y = slider(ctx, "Sichtfeld", Math.round(fov) + "°", x1, y, (fov - 20f) / 90f, f -> fov = 20f + f * 90f);
        y = slider(ctx, "Uhrzeit", String.format("%02d:%02d", (int) hour, (int) (hour % 1 * 60)), x1, y, hour / 24f, f -> setHour(Math.min(23.9f, f * 24f)));
        y = stepper(ctx, "Pose", posing ? Emote.values()[pose].label() : "Keine", x1, y, mx, my, this::stepPose);
        if (posing) y = slider(ctx, frozen ? "Moment" : "Moment (läuft)", frozen ? Math.round(moment * 100) + " %" : "Ziehen hält an", x1, y, moment, f -> {
            frozen = true;
            moment = f;
            showPose();
        });
        y = stepper(ctx, "Look", look < 0 ? (hadLook ? "Ohne" : "Wie jetzt") : looks.get(look).name(), x1, y, mx, my, this::stepLook);
        y = stepper(ctx, "Format", FORMATS.get(format).name(), x1, y, mx, my, by -> format = Math.floorMod(format + by, FORMATS.size()));

        int by = y + 4;
        button(ctx, "Hilfslinien", x1 + 12, by, 62, thirds, false, mx, my, () -> thirds = !thirds);
        button(ctx, "Foto machen", x1 + 78, by, CARD - 90, false, true, mx, my, this::start);
        GuiRender.scaledText(ctx, "Ziehen dreht, Mausrad geht näher, Enter knipst", x1 + 12, by + 25, 0.72f, GuiRender.ASH);
        ctx.pose().popMatrix();

        long since = System.currentTimeMillis() - flashAt;
        if (since < 260) ctx.fill(0, 0, width, height, GuiRender.withAlpha(0xFFFFFFFF, Math.round(200 * (1f - since / 260f))));
    }

    /** The part of the window that will be the picture, {x, y, width, height}, in the units given. */
    private int[] part(int w, int h) {
        float ratio = FORMATS.get(format).ratio();
        if (ratio == 0f) return new int[]{0, 0, w, h};
        int pw = Math.min(w, Math.round(h * ratio)), ph = Math.min(h, Math.round(w / ratio));
        return new int[]{(w - pw) / 2, (h - ph) / 2, pw, ph};
    }

    private void frame(GuiGraphics ctx) {
        int[] p = part(width, height);
        int x2 = p[0] + p[2], y2 = p[1] + p[3];
        ctx.fill(0, 0, width, p[1], 0xB0000000);
        ctx.fill(0, y2, width, height, 0xB0000000);
        ctx.fill(0, p[1], p[0], y2, 0xB0000000);
        ctx.fill(x2, p[1], width, y2, 0xB0000000);
        if (!thirds) return;
        for (int i = 1; i < 3; i++) {
            int x = p[0] + p[2] * i / 3, y = p[1] + p[3] * i / 3;
            ctx.fill(x, p[1], x + 1, y2, 0x60FFFFFF);
            ctx.fill(p[0], y, x2, y + 1, 0x60FFFFFF);
        }
    }

    private int slider(GuiGraphics ctx, String name, String value, int x1, int y, float at, Consumer<Float> set) {
        int left = x1 + 12, wide = CARD - 24;
        GuiRender.text(ctx, name, left, y, GuiRender.INK);
        GuiRender.scaledText(ctx, value, left + wide - GuiRender.scaledWidth(value, 0.85f), y + 1, 0.85f, GuiRender.ASH);
        GuiRender.slider(ctx, left, y + 10, wide, at, 0x33FFFFFF, accent, 0xFFFFFFFF);
        spots.add(new Spot(left - 4, y + 8, left + wide + 4, y + 20, x -> set.accept((float) Mth.clamp((x - left) / wide, 0, 1)), true));
        return y + ROW;
    }

    private int stepper(GuiGraphics ctx, String name, String value, int x1, int y, double mx, double my, Consumer<Integer> step) {
        int left = x1 + 12, right = x1 + CARD - 12, from = left + 44;
        GuiRender.text(ctx, name, left, y + 4, GuiRender.INK);
        GuiRender.pill(ctx, from, y, right, y + 16, 0x14FFFFFF);
        String fits = GuiRender.trimToWidth(value, right - from - 36);
        GuiRender.text(ctx, fits, (from + right - GuiRender.width(fits)) / 2, y + 4, GuiRender.INK);
        for (int side = 0; side < 2; side++) {
            int bx = side == 0 ? from : right - 16, by = side == 0 ? -1 : 1;
            boolean hover = mx >= bx && mx < bx + 16 && my >= y && my < y + 16;
            GuiRender.icon(ctx, side == 0 ? "chevron_left" : "chevron_right", bx + 4, y + 4, 8, hover ? accent : GuiRender.ASH);
            spots.add(new Spot(bx, y, bx + 16, y + 16, x -> step.accept(by), false));
        }
        return y + ROW;
    }

    private void button(GuiGraphics ctx, String label, int x, int y, int w, boolean on, boolean main, double mx, double my, Runnable click) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 18;
        int fill = main ? GuiRender.blend(accent, 0xFFFFFFFF, hover ? 0.15f : 0f) : on ? GuiRender.withAlpha(accent, 0x59) : hover ? 0x24FFFFFF : 0x14FFFFFF;
        GuiRender.pill(ctx, x, y, x + w, y + 18, fill);
        GuiRender.text(ctx, label, x + (w - GuiRender.width(label)) / 2, y + 5, main ? GuiRender.onAccent(accent) : GuiRender.INK);
        spots.add(new Spot(x, y, x + w, y + 18, at -> click.run(), false));
    }

    // ------------------------------------------------------------ what the card does

    private void setHour(float to) {
        if (time == null) return;
        hour = to;
        timeChanged = true;
        for (Setting<?> s : time.settings()) {
            if (s.getName().equals("Time")) s.fromJson(new com.google.gson.JsonPrimitive(TimeChanger.OWN));
            if (s.getName().equals("Uhrzeit")) s.fromJson(new com.google.gson.JsonPrimitive(hour));
        }
        time.setEnabled(true);
    }

    private void stepPose(int by) {
        int n = Emote.values().length;
        // -1 is none, one more place in the round.
        pose = Math.floorMod(pose + 1 + by, n + 1) - 1;
        frozen = false;
        showPose();
    }

    private void showPose() {
        Emote emote = pose < 0 ? null : Emote.values()[pose];
        EmotePlayer.preview(emote);
        // A looping one has no end: its first four seconds are enough to choose from.
        if (emote != null) EmotePlayer.holdPreview(frozen ? moment * Math.max(0.1f, (emote.isLooping() ? 4f : emote.duration()) - 0.02f) : -1f);
    }

    private void stepLook(int by) {
        look = Math.floorMod(look + 1 + by, looks.size() + 1) - 1;
        // A look brings its own time of day; the one set here is over with it.
        if (timeChanged) {
            timeBefore.forEach(Setting::fromJson);
            time.setEnabled(timeOn);
            timeChanged = false;
        }
        lookChanged = true;
        if (look < 0) Looks.off();
        else Looks.apply(looks.get(look));
        if (time != null && time.isEnabled()) hour = (time.getOverrideTicks() / 1000f + 6f) % 24f;
    }

    /** Two frames without the card first: the picture is what the game drew last. */
    private void start() {
        if (countdown < 0) countdown = 2;
    }

    private void shoot() {
        int n = 1;
        File folder = new File(minecraft.gameDirectory, "screenshots");
        String stamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss"));
        String name = "blossom-foto-" + stamp + ".png";
        while (new File(folder, name).exists()) name = "blossom-foto-" + stamp + "_" + ++n + ".png";
        File file = new File(folder, name);
        float ratio = FORMATS.get(format).ratio();
        Screenshot.grab(minecraft.gameDirectory, name, minecraft.getMainRenderTarget(), 1, message -> {
            if (ratio != 0f) crop(file);
            Minecraft.getInstance().execute(() -> {
                if (minecraft.player != null) minecraft.player.displayClientMessage(message, false);
            });
        });
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.SPYGLASS_USE, 1.4f));
        flashAt = System.currentTimeMillis();
    }

    /** Off the game's thread, once the file is written. */
    private void crop(File file) {
        try {
            BufferedImage whole = ImageIO.read(file);
            if (whole == null) return;
            int[] p = part(whole.getWidth(), whole.getHeight());
            BufferedImage part = new BufferedImage(p[2], p[3], BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < p[3]; y++) for (int x = 0; x < p[2]; x++) part.setRGB(x, y, whole.getRGB(p[0] + x, p[1] + y));
            ImageIO.write(part, "png", file);
        } catch (java.io.IOException | RuntimeException e) {
            CrystalClient.LOGGER.warn("[Blossom] Foto nicht zugeschnitten: {}", e.toString());
        }
    }

    /** For the world test: this pose held in the middle, this format, seen from here. */
    public void setForTest(int pose, int format, float turn) {
        this.pose = pose;
        this.format = format;
        yaw += turn;
        frozen = true;
        showPose();
    }
    public void shootForTest() { start(); }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        float scale = CrystalMenu.uiScale();
        double x = click.x() / scale, y = click.y() / scale;
        for (Spot s : spots) if (s.contains(x, y)) {
            s.press.accept(x);
            held = s.drags ? s : null;
            return true;
        }
        turning = true;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        if (held != null) held.press.accept(click.x() / CrystalMenu.uiScale());
        else if (turning) {
            yaw += (float) dx * 0.5f;
            pitch = Mth.clamp(pitch + (float) dy * 0.5f, -89f, 89f);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        held = null;
        turning = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        distance = Mth.clamp(distance - (float) vertical * 0.4f, 1f, 8f);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            start();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        return super.keyPressed(input);
    }
}
