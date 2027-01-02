package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.config.Looks;
import dev.crystal.client.module.BooleanSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The looks: a tile each, one click changes the whole game behind the window, a second one brings the old settings back. */
public class LooksScreen extends PanelScreen {

    private static final String[] TABS = {"Alle", "Fertige", "Eigene"};
    private static final int TILE_H = 106, GAP = 8, FOOT = 28, PIC_W = 192, PIC_H = 96;

    private int tab;
    private float scroll, scrollTarget;
    private long lastFrame = System.currentTimeMillis();
    private String toast;
    private long toastAt;
    /** The look whose name is being typed. */
    private Looks.Look naming;
    private final StringBuilder name = new StringBuilder();
    /** The look a first right click asked about. */
    private Looks.Look deleting;

    private record Spot(Box box, Runnable click, Runnable rightClick) {}
    private final List<Spot> spots = new ArrayList<>();
    private Box gridBox;

    public LooksScreen() {
        super(dev.crystal.client.util.Lang.literal("Looks"));
        Looks.open();
    }

    @Override
    int railIndex() { return 4; }

    private void toast(String text) {
        toast = text;
        toastAt = System.currentTimeMillis();
    }

    private List<Looks.Look> shown() {
        List<Looks.Look> all = new ArrayList<>();
        // One's own first: they are what one comes back for.
        if (tab != 1) all.addAll(Looks.own());
        if (tab != 2) all.addAll(Looks.ready());
        String q = search.toString().trim().toLowerCase(Locale.ROOT);
        all.removeIf(l -> !(l.name() + " " + l.line()).toLowerCase(Locale.ROOT).contains(q));
        return all;
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        scroll = GuiRender.approach(scroll, scrollTarget, dt, 16f);
        spots.clear();

        beginPanel(ctx);
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) Math.round(p[0]), my = (int) Math.round(p[1]);
        renderRail(ctx, mx, my);
        String active = Looks.active();
        renderHeader(ctx, "Looks", active == null ? "Ein Klick, und das ganze Spiel sieht anders aus" : active + " ist an", TABS, null, tab, mx, my, dt);

        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD, top = panelY() + HEADER_H + 8, bottom = panelY() + panelH() - FOOT;
        List<Looks.Look> looks = shown();
        int inner = x2 - x1 - 6, cols = Math.max(2, (inner + GAP) / (150 + GAP)), w = (inner - (cols - 1) * GAP) / cols;
        gridBox = new Box(x1, top, x2, bottom);
        float most = Math.max(0, (looks.size() + cols - 1) / cols * (TILE_H + GAP) - (bottom - top));
        scrollTarget = Mth.clamp(scrollTarget, 0, most);
        scroll = Mth.clamp(scroll, 0, most);
        ctx.enableScissor(x1, top, x2, bottom);
        for (int i = 0; i < looks.size(); i++) {
            int x = x1 + i % cols * (w + GAP), y = top + i / cols * (TILE_H + GAP) - Math.round(scroll);
            if (y + TILE_H < top || y > bottom) continue;
            tile(ctx, looks.get(i), new Box(x, y, x + w, y + TILE_H), mx, my);
        }
        ctx.disableScissor();
        if (most > 0) {
            int view = bottom - top, thumb = Math.max(18, Math.round(view * view / (view + most))), y = top + Math.round((view - thumb) * scroll / most);
            GuiRender.pill(ctx, x2 - 3, y, x2, y + thumb, 0x33FFFFFF);
        }
        if (looks.isEmpty()) {
            String none = tab == 2 && search.length() == 0 ? "Noch keine eigenen. Stell alles ein, wie du magst, und klick unten auf Speichern" : "Nichts gefunden";
            GuiRender.text(ctx, GuiRender.trimToWidth(none, inner), x1, top + 6, colMuted);
        }
        foot(ctx, x1, x2, mx, my);

        if (toast != null && now - toastAt < 2800) {
            int tw = GuiRender.width(toast) + 20, x = panelX() + (panelW() - tw) / 2, y = panelY() + panelH() - FOOT - 24;
            GuiRender.pill(ctx, x, y, x + tw, y + 18, 0xF20C050A);
            GuiRender.pillOutline(ctx, x, y, x + tw, y + 18, colAccent);
            GuiRender.text(ctx, toast, x + 10, y + 5, GuiRender.INK);
        }
        endPanel(ctx);
    }

    private void tile(GuiGraphics ctx, Looks.Look look, Box b, int mx, int my) {
        boolean on = look.name().equals(Looks.active()), hover = gridBox.contains(mx, my) && b.contains(mx, my), typing = naming == look;
        GuiRender.roundedRect(ctx, b.x1, b.y1, b.x2, b.y2, 9, on ? GuiRender.withAlpha(colAccent, 0x38) : GuiRender.tone(colAccent, hover ? 0.12f : 0.06f));
        int px1 = b.x1 + 4, px2 = b.x2 - 4, py1 = b.y1 + 4, py2 = b.y2 - 32;
        picture(ctx, look, px1, py1, px2, py2);
        GuiRender.roundedOutline(ctx, b.x1, b.y1, b.x2, b.y2, 9, on ? colAccent : GuiRender.tone(colAccent, hover ? 0.4f : 0.14f));
        String caret = System.currentTimeMillis() / 500 % 2 == 0 ? "_" : " ";
        GuiRender.text(ctx, GuiRender.trimToWidth(typing ? name + caret : look.name(), b.x2 - b.x1 - 16), b.x1 + 8, b.y2 - 27, on ? colAccent : colText);
        String line = typing ? "Namen tippen, Enter" : look == deleting ? "Nochmal Rechtsklick löscht" : on ? "An. Klick macht ihn aus" : hover && look.own() ? "Rechtsklick löscht" : look.line();
        GuiRender.scaledText(ctx, GuiRender.trimToWidth(line, Math.round((b.x2 - b.x1 - 16) / 0.78f)), b.x1 + 8, b.y2 - 14, 0.78f, colMuted);

        Box seen = new Box(b.x1, Math.max(b.y1, gridBox.y1), b.x2, Math.min(b.y2, gridBox.y2));
        spots.add(new Spot(seen, () -> {
            if (on) Looks.off();
            else Looks.apply(look);
            colAccent = CrystalClient.getInstance().getThemeManager().getAccent();
        }, !look.own() ? null : () -> {
            if (deleting != look) {
                deleting = look;
                return;
            }
            deleting = null;
            if (on) Looks.off();
            Looks.delete(look);
            toast(look.name() + " gelöscht");
        }));
    }

    /** The look in the real game, or for one's own a small painted scene in its colours. */
    private void picture(GuiGraphics ctx, Looks.Look look, int x1, int y1, int x2, int y2) {
        int w = x2 - x1, h = y2 - y1;
        if (!look.own()) {
            Identifier id = Identifier.fromNamespaceAndPath("crystal", "textures/gui/looks/" + look.id() + ".png");
            if (minecraft.getResourceManager().getResource(id).isPresent()) {
                // As wide as the tile; what is too high is cut off evenly.
                int shown = Math.min(PIC_H, Math.round(PIC_W * h / (float) w));
                ctx.blit(RenderPipelines.GUI_TEXTURED, id, x1, y1, 0f, (PIC_H - shown) / 2f, w, h, PIC_W, shown, PIC_W, PIC_H);
                return;
            }
        }
        ctx.fillGradient(x1, y1, x2, y2, look.top(), look.bottom());
        int sun = GuiRender.blend(look.bottom(), 0xFFFFFFFF, 0.6f);
        GuiRender.circle(ctx, x1 + w * 3 / 4, y1 + h * 2 / 5, 7, GuiRender.withAlpha(sun, 0x50));
        GuiRender.circle(ctx, x1 + w * 3 / 4, y1 + h * 2 / 5, 5, sun);
        // Two rows of blocky hills, the far one nearer to the sky's colour.
        for (int row = 0; row < 2; row++) {
            int color = GuiRender.blend(look.top(), 0xFF08060A, row == 0 ? 0.45f : 0.8f);
            for (int x = 0; x < w; x += 6) {
                int high = (int) (h * (row == 0 ? 0.34f : 0.2f) + Math.round(Math.sin(x * 0.07 + row * 2) * 1.6 + Math.sin(x * 0.19) * 0.8) * 3);
                ctx.fill(x1 + x, y2 - high, Math.min(x2, x1 + x + 6), y2, color);
            }
        }
    }

    private int chip(GuiGraphics ctx, String label, int x, int y, boolean on, int mx, int my, Runnable click) {
        Box box = new Box(x, y, x + GuiRender.width(label) + 14, y + 14);
        chip(ctx, box, label, on, box.contains(mx, my), colAccent);
        spots.add(new Spot(box, click, null));
        return box.x2 + 4;
    }

    private void foot(GuiGraphics ctx, int x1, int x2, int mx, int my) {
        int line = panelY() + panelH() - FOOT, y = line + 7;
        ctx.fill(panelX(), line, panelX() + panelW() - 1, line + 1, 0x12FFFFFF);
        int x = chip(ctx, "Speichern", x1, y, true, mx, my, () -> {
            Looks.Look saved = Looks.save("Mein Look");
            if (saved == null) {
                toast("Alle " + Looks.MAX_OWN + " Plätze sind belegt");
                return;
            }
            if (tab == 1) tab = 0;
            search.setLength(0);
            scrollTarget = 0;
            naming = saved;
            name.setLength(0);
        });
        x = chip(ctx, "Code einfügen", x, y, false, mx, my, () -> {
            Looks.Look got = Looks.fromCode(minecraft.keyboardHandler.getClipboard());
            if (got == null) toast("In der Zwischenablage ist kein Look-Code");
            else {
                Looks.apply(got);
                toast(got.name() + " ist drin und an");
            }
        });
        if (minecraft.player != null) {
            String photo = "Fotomodus";
            chip(ctx, photo, x2 - GuiRender.width(photo) - 14, y, false, mx, my, () -> minecraft.setScreen(new PhotoScreen()));
        }
        Looks.Look active = null;
        for (Looks.Look l : Looks.own()) if (l.name().equals(Looks.active())) active = l;
        for (Looks.Look l : Looks.ready()) if (l.name().equals(Looks.active())) active = l;
        if (active == null) return;
        Looks.Look now = active;
        x = chip(ctx, "Code kopieren", x, y, false, mx, my, () -> {
            minecraft.keyboardHandler.setClipboard(Looks.code(now));
            toast("Kopiert. Schick ihn einem Freund");
        });
        List<dev.crystal.client.module.Setting<?>> quick = quick();
        if (quick.isEmpty()) return;
        boolean on = quick.stream().allMatch(s -> s instanceof BooleanSetting b ? b.getValue() : "Niedrig".equals(s.getValue()));
        chip(ctx, "Mehr FPS", x, y, on, mx, my, () -> {
            for (var s : quick) {
                if (s instanceof BooleanSetting b) b.setValue(!on);
                else if (s instanceof dev.crystal.client.module.EnumSetting e) e.setValue(on ? "Mittel" : "Niedrig");
            }
            CrystalClient.getInstance().getConfigManager().save();
        });
    }

    /** The fast mode of the sky and the light, where the version has them. */
    private static List<dev.crystal.client.module.Setting<?>> quick() {
        List<dev.crystal.client.module.Setting<?>> found = new ArrayList<>();
        for (String module : new String[]{"Himmel", "Blossom-Shader"}) CrystalClient.getInstance().getModuleManager().getModuleByName(module).ifPresent(m -> {
            if (m.isEnabled()) m.settings().forEach(s -> { if (s.getName().equals("Schneller Modus") || s.getName().equals("Qualität")) found.add(s); });
        });
        return found;
    }

    // ------------------------------------------------------------ input

    private void finishName() {
        if (naming == null) return;
        String typed = name.toString().trim();
        if (!typed.isEmpty() && !Looks.rename(naming, typed)) toast("Den Namen gibt es schon");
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
        for (int i = 0; i < tabBoxes.size(); i++) if (tabBoxes.get(i).contains(mx, my)) {
            tab = i;
            scroll = scrollTarget = 0;
            return true;
        }
        for (Spot s : List.copyOf(spots)) {
            if (!s.box.contains(mx, my)) continue;
            Runnable action = click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? s.rightClick : s.click;
            if (click.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT) deleting = null;
            if (action != null) action.run();
            return true;
        }
        deleting = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scrollTarget -= (float) vertical * 30f;
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        char chr = (char) input.codepoint();
        if (!input.isAllowedChatCharacter() || chr < 32) return super.charTyped(input);
        if (naming != null) {
            if (name.length() < Looks.MAX_NAME) name.append(chr);
            return true;
        }
        if (!searchFocused && chr == ' ') return super.charTyped(input);
        searchFocused = true;
        if (search.length() < 32) search.append(chr);
        scroll = scrollTarget = 0;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        boolean back = key == GLFW.GLFW_KEY_BACKSPACE, done = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (naming != null) {
            if (back && name.length() > 0) name.deleteCharAt(name.length() - 1);
            else if (done) finishName();
            return true;
        }
        if (searchFocused) {
            if (back && search.length() > 0) search.deleteCharAt(search.length() - 1);
            else if (done) searchFocused = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || dev.crystal.client.module.misc.CrystalMenu.isKey(key)) { onClose(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        finishName();
        super.onClose();
    }
}
