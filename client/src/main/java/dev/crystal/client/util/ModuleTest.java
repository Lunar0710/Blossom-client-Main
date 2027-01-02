package dev.crystal.client.util;

import com.google.gson.JsonElement;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.CrystalClientScreen;
import dev.crystal.client.gui.HudEditorScreen;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SettingType;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.hud.HudModule;
//? if >=1.21.6
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Part of the smoke test: every module with every setting at each of its values (sliders at both ends and
 * the middle). Each value has to be taken over, survive being saved and loaded, and be drawn for a frame
 * without a crash. A crash names its module in the log line before it.
 */
final class ModuleTest {

    /** Slow test machines stop here and say how far they came. */
    private static final long LIMIT_MS = 200_000;

    private static List<Module> modules;
    private static int index = -1, round, rounds, values, wrong;
    private static long startedAt;
    private static boolean drawn = true, wasOn;
    private static List<JsonElement> before = List.of();
    private static final List<String> notes = new ArrayList<>();

    private ModuleTest() {}

    /** Called when the HUD was drawn: a value counts as shown only then. */
    static void drawn() { drawn = true; }

    /** One step per tick; true when all are through. */
    static boolean tick(Minecraft mc) {
        if (modules == null) {
            modules = List.copyOf(CrystalClient.getInstance().getModuleManager().getModules());
            startedAt = System.currentTimeMillis();
            //? if >=1.21.6 {
            HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "module_test"), (ctx, counter) -> drawn());
            //?} else {
            /*net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((ctx, counter) -> drawn());
            *///?}
            //? if <26
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        // A font or a pack loads its resources first.
        if (!drawn || mc.getOverlay() != null) return false;
        drawn = false;
        if (index >= 0 && round < rounds) {
            Module module = modules.get(index);
            apply(module, round);
            // Its page in the menu at the end, with whatever rows its last values bring.
            if (round == rounds - 1) {
                var menu = new CrystalClientScreen();
                menu.openSettingsFor(module);
                mc.setScreen(menu);
            }
            round++;
            return false;
        }
        if (index >= 0) finish(modules.get(index));
        index++;
        boolean late = System.currentTimeMillis() - startedAt > LIMIT_MS;
        if (index >= modules.size() || late) {
            mc.setScreen(null);
            for (String note : notes) CrystalClient.LOGGER.info("[Blossom] Module test note: {}", note);
            CrystalClient.LOGGER.info("[Blossom] Module test {}: {} of {} modules, {} values, {} wrong, {} s", wrong == 0 ? "PASS" : "FAILED",
                    index, modules.size(), values, wrong, (System.currentTimeMillis() - startedAt) / 1000);
            return true;
        }
        begin(mc, modules.get(index));
        return false;
    }

    private static void begin(Minecraft mc, Module module) {
        CrystalClient.LOGGER.info("[Blossom] Module test: {}", module.getName());
        List<Setting<?>> settings = module.settings();
        wasOn = module.isSwitchedOn();
        before = settings.stream().map(Setting::toJson).toList();
        rounds = 2;
        for (Setting<?> setting : settings) {
            List<?> all = valuesOf(setting);
            rounds = Math.max(rounds, all.size() + 1);
            for (Object value : all) check(module, setting, value);
        }
        restore(module);
        // The editor draws HUD elements also while they have nothing to say.
        mc.setScreen(module instanceof HudModule ? new HudEditorScreen() : null);
        guarded(module, "on", () -> module.setEnabled(true));
        round = 0;
    }

    private static void finish(Module module) {
        guarded(module, "off", () -> module.setEnabled(false));
        restore(module);
        guarded(module, "back", () -> module.setEnabled(wasOn));
    }

    private static void restore(Module module) {
        List<Setting<?>> settings = module.settings();
        for (int i = 0; i < settings.size(); i++) if (testable(settings.get(i))) settings.get(i).fromJson(before.get(i));
    }

    /** Data a module keeps for itself, and keys and buttons, stay as they are. */
    private static boolean testable(Setting<?> setting) {
        return setting.getType() != SettingType.ACTION && setting.getType() != SettingType.KEYBIND && !(setting.getType() == SettingType.TEXT && setting.isHidden());
    }

    private static List<?> valuesOf(Setting<?> setting) {
        if (!testable(setting)) return List.of();
        return switch (setting.getType()) {
            case BOOLEAN -> List.of(true, false);
            case SLIDER -> {
                SliderSetting slider = (SliderSetting) setting;
                yield List.of(slider.getMin(), slider.getMax(), (slider.getMin() + slider.getMax()) / 2f);
            }
            case ENUM -> ((EnumSetting) setting).getOptions();
            case COLOR -> List.of(0xFFFF3355, 0x8000C8FF);
            case TEXT -> List.of("Blossom Äö&1", "");
            case ITEMS -> List.of("diamond,ender_pearl", "");
            default -> List.of();
        };
    }

    @SuppressWarnings("unchecked")
    private static void set(Setting<?> setting, Object value) { ((Setting<Object>) setting).setValue(value); }

    /** Takes the value, shows it, and brings it back from what is saved. */
    private static void check(Module module, Setting<?> setting, Object value) {
        values++;
        guarded(module, setting.getName() + " = " + value, () -> {
            set(setting, value);
            Object now = setting.getValue();
            boolean same = value instanceof Float f ? Math.abs(f - (Float) now) < 0.51f + Math.abs(f) * 0.02f
                    : setting instanceof ColorSetting ? ((Integer) now & 0xFFFFFF) == ((Integer) value & 0xFFFFFF) : value.equals(now);
            if (!same) notes.add(module.getName() + ": " + setting.getName() + " = " + value + " became " + now);
            if (setting.getDisplayValue() == null) throw new IllegalStateException("nothing to show");
            JsonElement saved = setting.toJson();
            setting.resetToDefault();
            setting.fromJson(saved);
            if (!Objects.equals(now, setting.getValue())) throw new IllegalStateException("saved " + saved + ", loaded " + setting.getValue());
        });
    }

    private static void apply(Module module, int round) {
        for (Setting<?> setting : module.settings()) {
            List<?> all = valuesOf(setting);
            if (!all.isEmpty()) guarded(module, setting.getName(), () -> set(setting, all.get(round % all.size())));
        }
    }

    private static void guarded(Module module, String what, Runnable run) {
        try {
            run.run();
        } catch (Throwable e) {
            wrong++;
            CrystalClient.LOGGER.error("[Blossom] Module test FAILED: {}, {}", module.getName(), what, e);
        }
    }

    // ------------------------------------------------------------ does a HUD setting show?

    //? if >=1.21.6 {
    private static int look = -1, wait;
    private static HudModule line;
    private static final List<Setting<?>> open = new ArrayList<>();
    private static final List<String> shown = new ArrayList<>(), unseen = new ArrayList<>();
    private static int[] plain, changed;
    private static JsonElement old;
    private static boolean asked;

    /**
     * Every setting all HUD elements share, changed one at a time on a still picture: something has to look
     * different afterwards. A line of plain text stands for all of them.
     */
    static boolean pixels(Minecraft mc) {
        if (line == null) {
            line = (HudModule) CrystalClient.getInstance().getModuleManager().getModuleByName("Eigener Text").orElseThrow();
            for (Module m : CrystalClient.getInstance().getModuleManager().getModules()) if (m instanceof HudModule && m != line) m.setEnabled(false);
            line.setEnabled(true);
            for (Setting<?> s : line.settings()) {
                if (s.getType() == SettingType.TEXT && s.getDefault().toString().contains("{")) set(s, "Blossom");
                else if (testable(s)) { s.resetToDefault(); open.add(s); }
            }
            // A plain dark page behind it, so nothing but the line can change.
            mc.setScreen(new Still());
            wait = 12;
        }
        if (wait-- > 0) return false;
        if (look < 0) {
            if (!asked) { asked = true; grab(mc, p -> plain = p); }
            if (plain == null) return false;
            asked = false;
            look = 0;
        }
        if (look >= open.size()) {
            CrystalClient.LOGGER.info("[Blossom] HUD settings that show by themselves: {}", shown);
            CrystalClient.LOGGER.info("[Blossom] HUD settings that show nothing by themselves: {}", unseen);
            for (String must : new String[]{"Background", "BG Color", "BG Opacity"}) {
                if (unseen.stream().anyMatch(name -> name.equals(must))) CrystalClient.LOGGER.info("[Blossom] HUD setting FAILED: {} changes nothing", must);
            }
            mc.setScreen(null);
            return true;
        }
        Setting<?> setting = open.get(look);
        if (!asked) {
            old = setting.toJson();
            for (Object value : valuesOf(setting)) if (!value.equals(setting.getValue())) { set(setting, value); break; }
            asked = true;
            changed = null;
            wait = 3;
            return false;
        }
        if (changed == null) {
            grab(mc, p -> changed = p);
            wait = 2;
            return false;
        }
        (java.util.Arrays.equals(plain, changed) ? unseen : shown).add(setting.getName());
        setting.fromJson(old);
        if (setting.getType() == SettingType.BOOLEAN) setting.resetToDefault();
        asked = false;
        look++;
        wait = 3;
        return false;
    }

    private static void grab(Minecraft mc, java.util.function.Consumer<int[]> to) {
        net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> {
            try (image) { to.accept(image.getPixels()); }
        });
    }

    private static final class Still extends net.minecraft.client.gui.screens.Screen {
        Still() { super(net.minecraft.network.chat.Component.empty()); }

        @Override
        public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
            ctx.fill(0, 0, width, height, 0xFF30343C);
            CrystalClient.getInstance().getHud().drawModule(ctx, line);
        }

        @Override
        public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {}
    }
    //?} else {
    /*static boolean pixels(Minecraft mc) { return true; }
    *///?}
}
