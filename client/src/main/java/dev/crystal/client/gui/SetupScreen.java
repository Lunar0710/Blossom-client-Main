package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.CrystalPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Settings at the right edge (the shield is on the left) with the running game beside them: what you see is the game itself, not a
 * drawing of it. Without a module it is the first start's list, asked once in the first world;
 * with one it shows that module's settings (a click on the preview in the menu).
 *
 * The game shows what the settings are about while this is open: fire and a shield
 * (MixinEntity, MixinItemInHandRenderer), a slow look around for motion blur (MixinCamera)
 * and now and then a totem, a ghost or a ring. All of it only on your own screen.
 */
public class SetupScreen extends Screen {

    private static final int ROW = 22;

    private final Screen back;
    private final Module module;
    private int panelW, panelX, page, demoAt;
    /** The colour buttons, for the swatch drawn on each. */
    private final java.util.Map<Button, ColorSetting> swatches = new java.util.LinkedHashMap<>();
    private static Boolean due;

    public SetupScreen(Screen back) { this(back, null); }

    public SetupScreen(Screen back, Module module) {
        super(dev.crystal.client.util.Lang.literal(module == null ? "Blossom einrichten" : module.getName()));
        this.back = back;
        this.module = module;
    }

    private static Path done() { return CrystalPaths.root().resolve("config").resolve("setup-done"); }

    /** Whether it still has to be shown. Never in the test run, which opens it itself. */
    public static boolean due() {
        if (due == null) due = System.getProperty("crystal.smoke.screenshot") == null && !Files.exists(done());
        return due;
    }

    private static SetupScreen open() {
        return Minecraft.getInstance().screen instanceof SetupScreen s ? s : null;
    }

    private boolean about(String name) { return module == null || module.getName().equals(name); }

    /** Whether this module's own settings are open beside the game. */
    public static boolean shows(Module module) {
        SetupScreen s = open();
        return s != null && s.module == module;
    }

    /** Whether you are shown burning and with a shield. */
    public static boolean showsOverlays() {
        SetupScreen s = open();
        return s != null && s.about("Overlays");
    }

    /** How far the camera is turned to the side, in degrees: motion blur shows only while it moves. */
    public static float sway() {
        SetupScreen s = open();
        return s == null || !s.about("MotionBlur") || !on("MotionBlur") ? 0f : 9f * (float) Math.sin(System.currentTimeMillis() % 3142 / 500.0);
    }

    private static Module module(String name) {
        return CrystalClient.getInstance().getModuleManager().getModuleByName(name).orElse(null);
    }

    private static boolean on(String name) {
        Module m = module(name);
        return m != null && m.isEnabled();
    }

    @SuppressWarnings("unchecked")
    private static Setting<Float> number(String name, String setting) {
        Module m = module(name);
        if (m != null) for (Setting<?> s : m.settings()) if (s.getName().equals(setting)) return (Setting<Float>) s;
        return null;
    }

    @Override
    protected void init() {
        panelW = Math.min(170, width / 2 - 10);
        panelX = width - panelW;
        swatches.clear();
        int y = 30;
        if (module == null) {
            // Not every version has every module; what is missing leaves no gap.
            y = slider(y, "Schild tiefer", "Overlays", "Schild tiefer (%)", 60f);
            y = slider(y, "Feuer tiefer", "Overlays", "Feuer tiefer (%)", 60f);
            y = toggle(y, "Motion Blur", module("MotionBlur"));
            y = slider(y, "Blur Stärke", "MotionBlur", "Strength", 90f);
            Module menu = module("BlossomMenu");
            if (menu != null) for (Setting<?> s : menu.settings()) if (s.getName().equals("HUD-Stil")) { setting(y, s); y += ROW; }
        } else {
            toggle(y, "Modul", module);
            List<Setting<?>> all = module.settings().stream().<Setting<?>>map(s -> s).filter(s -> s instanceof SliderSetting
                    || s instanceof BooleanSetting || s instanceof EnumSetting || s instanceof ColorSetting).toList();
            int fit = Math.max(1, (height - 30 - 2 * ROW - 6) / ROW), pages = 1;
            if (all.size() > fit) {
                fit = Math.max(1, fit - 1);
                pages = (all.size() + fit - 1) / fit;
            }
            page = Math.floorMod(page, pages);
            for (Setting<?> s : all.subList(page * fit, Math.min(all.size(), (page + 1) * fit))) setting(y += ROW, s);
            if (pages > 1) button(height - 2 * ROW - 6, dev.crystal.client.util.Lang.literal("Mehr: " + (page + 1) + "/" + pages), b -> {
                page++;
                rebuildWidgets();
            });
        }
        button(height - ROW - 6, dev.crystal.client.util.Lang.literal("Fertig"), b -> onClose());
    }

    private Button button(int y, Component text, Button.OnPress press) {
        return addRenderableWidget(Button.builder(text, press).bounds(panelX + 8, y, panelW - 16, ROW - 2).build());
    }

    /** Returns where the next row goes. */
    private int toggle(int y, String label, Module m) {
        if (m == null) return y;
        button(y, state(label, m.isEnabled()), b -> {
            m.setEnabled(!m.isEnabled());
            b.setMessage(state(label, m.isEnabled()));
        });
        return y + ROW;
    }

    private static Component state(String label, boolean on) {
        return dev.crystal.client.util.Lang.literal(label + ": " + (on ? "AN" : "AUS"));
    }

    /** One of a module's settings: a slider, a switch, or a button that goes to the next choice. */
    private void setting(int y, Setting<?> setting) {
        String label = German.of(setting.getName());
        if (setting instanceof SliderSetting s) {
            addRenderableWidget(new AbstractSliderButton(panelX + 8, y, panelW - 16, ROW - 2, Component.empty(), Math.max(0f, Math.min(1f, s.fraction()))) {
                { updateMessage(); }

                @Override
                protected void updateMessage() { setMessage(dev.crystal.client.util.Lang.literal(label + ": " + s.getDisplayValue())); }

                @Override
                protected void applyValue() {
                    float raw = s.at((float) this.value), step = s.getStep();
                    s.setValue(step > 0f ? s.getMin() + Math.round((raw - s.getMin()) / step) * step : raw);
                }
            });
        } else if (setting instanceof BooleanSetting s) {
            button(y, state(label, s.getValue()), b -> {
                s.setValue(!s.getValue());
                b.setMessage(state(label, s.getValue()));
            });
        } else if (setting instanceof EnumSetting s) {
            button(y, dev.crystal.client.util.Lang.literal(label + ": " + German.of(s.getValue())), b -> {
                s.next();
                b.setMessage(dev.crystal.client.util.Lang.literal(label + ": " + German.of(s.getValue())));
            });
        } else if (setting instanceof ColorSetting s) {
            swatches.put(button(y, dev.crystal.client.util.Lang.literal(label + ": "), b -> minecraft.setScreen(new ColorPickScreen(this, s))), s);
        }
    }

    private int slider(int y, String label, String name, String setting, float max) {
        Setting<Float> s = number(name, setting);
        if (s == null) return y;
        addRenderableWidget(new AbstractSliderButton(panelX + 8, y, panelW - 16, ROW - 2, Component.empty(), Math.min(1f, s.getValue() / max)) {
            { updateMessage(); }

            @Override
            protected void updateMessage() {
                setMessage(dev.crystal.client.util.Lang.literal(label + ": " + Math.round(this.value * max) + " %"));
            }

            @Override
            protected void applyValue() {
                // Shield and fire only move while their module is on.
                Module m = module(name);
                if (name.equals("Overlays") && m != null && !m.isEnabled()) m.setEnabled(true);
                s.setValue((float) Math.round(this.value * max / 5) * 5);
            }
        });
        return y + ROW;
    }

    /** No blur and no dimming over the world, that is the picture. */
    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(panelX, 0, width, height, 0xD00B0609);
        ctx.fill(panelX - 1, 0, panelX, height, 0xFFFF4FAB);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        GuiRender.boldText(ctx, GuiRender.trimToWidth(getTitle().getString(), panelW - 24), panelX + 10, 11, GuiRender.INK);
        swatches.forEach((b, s) -> GuiRender.pill(ctx, b.getX() + b.getWidth() - 34, b.getY() + 6, b.getX() + b.getWidth() - 10, b.getY() + b.getHeight() - 6, 0xFF000000 | s.getValue()));
        if (minecraft.level == null) GuiRender.text(ctx, "In einer Welt siehst du es live", 12, 11, GuiRender.INK);
    }

    /** The world goes on, otherwise nothing in it would move. */
    @Override
    public boolean isPauseScreen() { return false; }

    /** Things that only happen now and then come round every few seconds. */
    @Override
    public void tick() {
        var player = minecraft.player;
        if (module == null || player == null || !module.isEnabled() || demoAt++ % 60 != 5) return;
        var ahead = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        if (module instanceof dev.crystal.client.module.player.TotemPops) {
            minecraft.gameRenderer.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING));
        } else if (module instanceof dev.crystal.client.module.render.PopGhost ghosts) {
            ghosts.ghosts().add(new dev.crystal.client.module.render.PopGhost.Ghost(ahead.x, ahead.y, ahead.z, player.getYRot() + 180f, 1.8f, false, System.currentTimeMillis()));
        } else if (module instanceof dev.crystal.client.module.render.JumpRings rings) {
            rings.rings().add(new dev.crystal.client.module.render.JumpRings.Ring(ahead.x, player.getY(), ahead.z, System.currentTimeMillis()));
        }
    }

    @Override
    public void onClose() {
        CrystalClient.getInstance().getConfigManager().save();
        if (module == null) {
            due = false;
            try {
                Files.createDirectories(done().getParent());
                Files.writeString(done(), "1");
            } catch (IOException e) {
                CrystalClient.LOGGER.warn("[Blossom] Setup could not be marked as done: {}", e.getMessage());
            }
        }
        minecraft.setScreen(back);
    }
}
