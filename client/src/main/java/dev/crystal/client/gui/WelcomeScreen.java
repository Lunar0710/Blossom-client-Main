package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.misc.CrystalMenu;
import dev.crystal.client.util.CrystalPaths;
import dev.crystal.client.util.Lang;
import dev.crystal.client.util.Wallpaper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Stands before the main menu the very first time: language, colours, HUD, how the game feels and
 * the keys to know. The flower beside it has five petals, one opens with every step. What needs a
 * world to look at (shield, fire, motion blur) is asked in the first one, by {@link SetupScreen}.
 */
public class WelcomeScreen extends Screen {

    private static final int STEPS = 5;
    private static Boolean due;

    /** Something to switch on: the module, what it shows, and what it is called here. */
    private record Choice(String module, String sample, String label) {}

    private static final List<Choice> HUD = List.of(
            new Choice("FPS", "144 FPS", "Bilder pro Sekunde"), new Choice("CPS", "9 | 12 CPS", "Deine Klicks"),
            new Choice("Ping", "23 ms", "Ping zum Server"), new Choice("Keystrokes", "W A S D", "Deine Tasten"),
            new Choice("ArmorDisplay", "87 %", "Deine Rüstung"), new Choice("Coordinates", "12 64 -8", "Deine Position"));
    private static final List<Choice> FEEL = List.of(
            new Choice("Fullbright", "Fullbright", "Auch Höhlen sind hell"),
            new Choice("ToggleSneakSprint", "Sprint umschalten", "Einmal drücken statt festhalten"),
            new Choice("MotionBlur", "Motion Blur", "Bewegungen ziehen weich nach"),
            new Choice("DamageNumbers", "Schaden anzeigen", "Zahlen über deinem Ziel"),
            new Choice("LowHealthWarning", "Warnung bei wenig Leben", "Der Bildrand schlägt wie ein Herz"));

    private record Hit(PanelScreen.Box box, Runnable action) {}

    private final Screen back;
    private final List<Hit> hits = new ArrayList<>();
    private final float[] open = new float[STEPS];
    private int step;
    /** The step the flower has turned to; it follows {@link #step}. */
    private float turned;
    private long lastFrame, stepAt = System.currentTimeMillis();
    private int accent, mx, my;

    public WelcomeScreen(Screen back) {
        super(Lang.literal("Willkommen bei Blossom"));
        this.back = back;
    }

    private static Path done() { return CrystalPaths.root().resolve("config").resolve("welcome-done"); }

    /** Whether it still has to be shown: not to anybody who has set Blossom up before, and never in the test run. */
    private static boolean due() {
        if (due == null) due = System.getProperty("crystal.smoke.screenshot") == null && !Files.exists(done()) && SetupScreen.due();
        return due;
    }

    /** Goes in front of the main menu once that is up. */
    public static void showIfDue(Minecraft mc) {
        if (mc.level == null && mc.getOverlay() == null && (mc.screen instanceof TitleScreen || mc.screen instanceof CrystalTitleScreen) && due())
            mc.setScreen(new WelcomeScreen(mc.screen));
    }

    private static Module module(String name) {
        return CrystalClient.getInstance().getModuleManager().getModuleByName(name).orElse(null);
    }

    /** One of the settings of the menu itself. */
    private static <T extends Setting<?>> T menu(Class<T> type, String name) {
        Module m = module("BlossomMenu");
        if (m != null) for (Setting<?> s : m.getSettings()) if (type.isInstance(s) && s.getName().equals(name)) return type.cast(s);
        return null;
    }

    private void go(int to) {
        if (to >= STEPS) { onClose(); return; }
        step = Math.max(0, to);
        stepAt = System.currentTimeMillis();
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        BlossomBackground.draw(ctx, width, height);
        ctx.fill(0, 0, width, height, 0xDB080509);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f), scale = CrystalMenu.uiScale();
        lastFrame = now;
        accent = CrystalClient.getInstance().getThemeManager().getAccent();
        turned = GuiRender.approach(turned, step, dt, 6f);
        for (int i = 0; i < STEPS; i++) open[i] = GuiRender.approach(open[i], i <= step ? 1f : 0f, dt, 7f);
        mx = Math.round(mouseX / scale);
        my = Math.round(mouseY / scale);
        hits.clear();

        GuiRender.setPixels(0);
        ctx.pose().pushMatrix();
        ctx.pose().scale(scale, scale);
        GuiRender.setPixels(Math.round(scale * GuiRender.pixels()));
        int w = Math.round(width / scale), h = Math.round(height / scale);
        float size = Math.min(h * 0.94f, w * 0.46f);
        flower(ctx, w * 0.18f, h / 2f, size);

        int x = Math.round(w * 0.45f), cw = Math.min(330, w - x - 18), y = Math.max(10, (h - 234) / 2);
        // The page comes in from the right.
        ctx.pose().pushMatrix();
        ctx.pose().translate(Math.round(16 * (1f - GuiRender.spring((now - stepAt) / 380f))), 0);
        GuiRender.text(ctx, "Schritt " + (step + 1) + " von " + STEPS, x, y, GuiRender.ASH);
        GuiRender.heading(ctx, TITLES[step], x, y + 13, 2f, GuiRender.INK);
        GuiRender.text(ctx, GuiRender.trimToWidth(BELOW[step], cw), x, y + 36, GuiRender.ASH);
        int top = y + 56;
        switch (step) {
            case 0 -> languages(ctx, x, top, cw);
            case 1 -> colours(ctx, x, top, cw);
            case 2 -> hud(ctx, x, top, cw);
            case 3 -> feel(ctx, x, top, cw);
            default -> keys(ctx, x, top, cw);
        }
        int by = y + 212;
        int bx = button(ctx, x, by, step == 0 || step == STEPS - 1 ? "Los geht's" : "Weiter", true, () -> go(step + 1));
        if (step > 0) button(ctx, bx, by, "Zurück", false, () -> go(step - 1));
        else button(ctx, bx, by, "Überspringen", false, this::onClose);
        ctx.pose().popMatrix();

        ctx.pose().popMatrix();
        GuiRender.setPixels(0);
    }

    private static final String[] TITLES = {"Willkommen bei Blossom", "Deine Farben", "Dein HUD", "Dein Spielgefühl", "Blossom ist bereit"};
    private static final String[] BELOW = {
            "Vier kurze Fragen, dann kannst du spielen.", "Für das Menü und alles, was Blossom zeichnet.",
            "Was willst du beim Spielen sehen?", "Alles lässt sich später im Menü ändern.", "Diese Tasten solltest du kennen."};

    // ---------------------------------------------------------------- the five pages

    private void languages(GuiGraphics ctx, int x, int y, int w) {
        String[][] all = {{Lang.ENGLISH, "Menus and modules"}, {Lang.GERMAN, "Menüs und Module"}};
        int cw = (w - 8) / 2;
        for (int i = 0; i < 2; i++) {
            String name = all[i][0];
            boolean on = Lang.german() == (i == 1);
            var box = card(ctx, x + i * (cw + 8), y, cw, 44, on, () -> Lang.choose(name));
            // Both stay in their own language.
            GuiRender.boldText(ctx, name, box.x1 + 12, y + 12, GuiRender.INK);
            GuiRender.text(ctx, net.minecraft.network.chat.Component.literal(all[i][1]), box.x1 + 12, y + 25, GuiRender.ASH);
        }
    }

    private void colours(GuiGraphics ctx, int x, int y, int w) {
        EnumSetting colour = menu(EnumSetting.class, "Akzentfarbe");
        BooleanSetting sync = menu(BooleanSetting.class, "Farben anpassen"), picture = menu(BooleanSetting.class, "Hintergrundbild");
        if (colour == null || sync == null || picture == null) return;
        int cw = (w - 4 * 6) / 5;
        List<String> names = colour.getOptions();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            boolean on = !sync.getValue() && name.equals(colour.getValue());
            var box = card(ctx, x + i % 5 * (cw + 6), y + i / 5 * 44, cw, 38, on, () -> { sync.setValue(false); colour.setValue(name); });
            int cx = (box.x1 + box.x2) / 2;
            Integer fixed = CrystalMenu.accentColor(name);
            if (fixed == null) GuiRender.blossomMark(ctx, cx, box.y1 + 14, 15, GuiRender.INK);
            else GuiRender.circle(ctx, cx, box.y1 + 14, 6, fixed);
            GuiRender.scaledText(ctx, name, cx - GuiRender.scaledWidth(name, 0.85f) / 2, box.y2 - 12, 0.85f, on ? GuiRender.INK : GuiRender.ASH);
        }
        row(ctx, x, y + 92, w, "Farben vom Hintergrundbild", Wallpaper.title().isEmpty() ? "Wie dein Desktop" : Wallpaper.title(),
                sync.getValue(), () -> sync.setValue(!sync.getValue()));
        row(ctx, x, y + 118, w, "Hintergrundbild im Menü", "Dein Desktop hinter den Modulen", picture.getValue(), () -> picture.setValue(!picture.getValue()));
    }

    private void hud(GuiGraphics ctx, int x, int y, int w) {
        int cw = (w - 12) / 3, i = 0;
        for (Choice c : HUD) {
            Module m = module(c.module);
            if (m == null) continue;
            boolean on = m.isEnabled();
            var box = card(ctx, x + i % 3 * (cw + 6), y + i / 3 * 50, cw, 44, on, () -> m.setEnabled(!m.isEnabled()));
            GuiRender.boldText(ctx, c.sample, box.x1 + (cw - GuiRender.boldWidth(c.sample)) / 2, box.y1 + 12, on ? GuiRender.INK : GuiRender.DIM);
            String label = GuiRender.trimToWidth(c.label, Math.round((cw - 8) / 0.85f));
            GuiRender.scaledText(ctx, label, box.x1 + (cw - GuiRender.scaledWidth(label, 0.85f)) / 2, box.y1 + 27, 0.85f, GuiRender.ASH);
            i++;
        }
        EnumSetting style = menu(EnumSetting.class, "HUD-Stil");
        if (style == null) return;
        GuiRender.text(ctx, "HUD-Stil", x, y + 113, GuiRender.INK);
        int right = x + w;
        for (int s = style.getOptions().size() - 1; s >= 0; s--) {
            String name = style.getOptions().get(s);
            int sw = GuiRender.width(name) + 22;
            var box = new PanelScreen.Box(right - sw, y + 107, right, y + 127);
            PanelScreen.chip(ctx, box, name, name.equals(style.getValue()), box.contains(mx, my), accent);
            hits.add(new Hit(box, () -> style.setValue(name)));
            right -= sw + 5;
        }
    }

    private void feel(GuiGraphics ctx, int x, int y, int w) {
        for (Choice c : FEEL) {
            Module m = module(c.module);
            if (m == null) continue;
            row(ctx, x, y, w, c.sample, c.label, m.isEnabled(), () -> m.setEnabled(!m.isEnabled()));
            y += 26;
        }
    }

    private void keys(GuiGraphics ctx, int x, int y, int w) {
        KeybindSetting key = menu(KeybindSetting.class, "Menu key");
        String[][] all = {{key == null ? "RSHIFT" : key.getDisplayValue(), "Blossom-Menü mit allen Modulen"}, {"C", "Zoom, mit dem Mausrad noch näher"}, {"B", "Emotes"}};
        for (String[] k : all) {
            int kw = Math.max(20, GuiRender.width(k[0]) + 14);
            GuiRender.roundedRect(ctx, x, y + 2, x + kw, y + 22, 5, GuiRender.withAlpha(accent, 0x99));
            GuiRender.roundedRect(ctx, x, y, x + kw, y + 19, 5, 0xFF1B171B);
            GuiRender.roundedOutline(ctx, x, y, x + kw, y + 19, 5, GuiRender.withAlpha(accent, 0xCC));
            GuiRender.text(ctx, k[0], x + (kw - GuiRender.width(k[0])) / 2, y + 6, GuiRender.INK);
            GuiRender.text(ctx, GuiRender.trimToWidth(k[1], w - kw - 12), x + kw + 12, y + 6, GuiRender.INK);
            y += 30;
        }
        if (SetupScreen.due()) GuiRender.text(ctx, GuiRender.trimToWidth("Schild, Feuer und Blur stellst du live in der ersten Welt ein.", w), x, y + 8, GuiRender.ASH);
    }

    // ---------------------------------------------------------------- its parts

    private PanelScreen.Box card(GuiGraphics ctx, int x, int y, int w, int h, boolean on, Runnable action) {
        var box = new PanelScreen.Box(x, y, x + w, y + h);
        GuiRender.card(ctx, x, y, x + w, y + h, 8, box.contains(mx, my) ? 1f : 0f, on ? GuiRender.withAlpha(accent, 0x24) : 0);
        if (on) GuiRender.roundedOutline(ctx, x, y, x + w, y + h, 8, accent);
        hits.add(new Hit(box, action));
        return box;
    }

    private void row(GuiGraphics ctx, int x, int y, int w, String label, String below, boolean on, Runnable action) {
        var box = new PanelScreen.Box(x, y, x + w, y + 23);
        GuiRender.card(ctx, x, y, x + w, y + 23, 7, box.contains(mx, my) ? 1f : 0f, 0);
        GuiRender.text(ctx, label, x + 9, y + 8, GuiRender.INK);
        int used = GuiRender.width(label) + 18;
        GuiRender.scaledText(ctx, GuiRender.trimToWidth(below, Math.round((w - used - 42) / 0.85f)), x + used, y + 9, 0.85f, GuiRender.ASH);
        GuiRender.switchPill(ctx, x + w - 32, y + 5, x + w - 8, y + 18, on ? 1f : 0f, accent);
        hits.add(new Hit(box, action));
    }

    /** Returns where the next one goes. */
    private int button(GuiGraphics ctx, int x, int y, String label, boolean first, Runnable action) {
        int w = GuiRender.width(label) + (first ? 36 : 20);
        var box = new PanelScreen.Box(x, y, x + w, y + 22);
        boolean hover = box.contains(mx, my);
        if (first) GuiRender.pill(ctx, x, y, x + w, y + 22, GuiRender.blend(accent, 0xFFFFFFFF, hover ? 0.18f : 0f));
        else if (hover) GuiRender.pill(ctx, x, y, x + w, y + 22, 0x18FFFFFF);
        GuiRender.text(ctx, label, x + (w - GuiRender.width(label)) / 2, y + 7, first ? GuiRender.onAccent(accent) : hover ? GuiRender.INK : GuiRender.ASH);
        hits.add(new Hit(box, action));
        return x + w + 6;
    }

    /** One petal for every step; the newest points at the page. Only tilted while it turns, so its edges stay clean. */
    private void flower(GuiGraphics ctx, float cx, float cy, float size) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        GuiRender.rotate(ctx, (float) Math.toRadians((step - turned) * 72f));
        for (int i = 0; i < STEPS; i++) {
            int place = Math.floorMod(i - step, STEPS);
            GuiRender.blossomPart(ctx, place, size, GuiRender.withAlpha(accent, 0x1E));
            if (open[i] > 0.01f) GuiRender.blossomPart(ctx, place, size * open[i], size, accent);
        }
        GuiRender.blossomPart(ctx, STEPS, size, accent);
        ctx.pose().popMatrix();
    }

    // ---------------------------------------------------------------- input

    private boolean press(double x, double y) {
        for (Hit hit : List.copyOf(hits)) {
            if (!hit.box.contains(x, y)) continue;
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
            hit.action.run();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        float scale = CrystalMenu.uiScale();
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && press(click.x() / scale, click.y() / scale)) return true;
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        switch (input.key()) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_RIGHT -> { go(step + 1); return true; }
            case GLFW.GLFW_KEY_BACKSPACE, GLFW.GLFW_KEY_LEFT -> { go(step - 1); return true; }
            default -> { return super.keyPressed(input); }
        }
    }

    /** For the test: goes to a page, and presses the first thing on it. */
    public void showForTest(int page) { go(page); }
    public void pressFirstForTest() { var box = hits.get(0).box; press(box.x1 + 2, box.y1 + 2); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        CrystalClient.getInstance().getConfigManager().save();
        due = false;
        try {
            Files.createDirectories(done().getParent());
            Files.writeString(done(), "1");
        } catch (IOException e) {
            CrystalClient.LOGGER.warn("[Blossom] Welcome could not be marked as done: {}", e.getMessage());
        }
        minecraft.setScreen(back);
    }
}
