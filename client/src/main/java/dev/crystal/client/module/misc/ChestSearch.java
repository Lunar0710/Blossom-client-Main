package dev.crystal.client.module.misc;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.mixin.ScreenInvoker;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/** A search box above chests and shulker boxes; what matches gets a coloured slot. It only shows, it never moves items. */
public class ChestSearch extends Module {

    private static final int W = 90, H = 14;

    private static Screen on;
    private static EditBox box;

    private boolean focus = false, inside = true;
    private int color = 0xFFFF6FAE;

    public ChestSearch() {
        super("Kisten-Suche", "Suchfeld über Kisten und Shulkern, Treffer leuchten", ModuleCategory.MISC);
    }

    private static ChestSearch module() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(ChestSearch.class);
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            ChestSearch module = module();
            int tall;
            if (screen instanceof ContainerScreen chest) tall = 114 + chest.getMenu().getRowCount() * 18;
            else if (screen instanceof ShulkerBoxScreen) tall = 167;
            else return;
            if (module == null) return;
            // Resizing the window builds the screen anew: what was typed stays.
            String typed = on == screen && box != null ? box.getValue() : "";
            EditBox made = new EditBox(mc.font, (width + 176) / 2 - W, Math.max(1, (height - tall) / 2 - H - 2), W, H, dev.crystal.client.util.Lang.literal("Suchen"));
            made.setHint(dev.crystal.client.util.Lang.literal("Suchen..."));
            made.setValue(typed);
            on = screen;
            box = ((ScreenInvoker) screen).crystal$add(made);
            if (module.focus) screen.setFocused(box);
            // While typing, E must not close the chest and Q must not drop anything.
            //? if >=1.21.9 {
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!made.isFocused() || event.key() == GLFW.GLFW_KEY_ESCAPE) return true;
                if (event.key() == GLFW.GLFW_KEY_ENTER) s.setFocused(null);
                else made.keyPressed(event);
                return false;
            });
            //?} else {
            /*ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scan, mods) -> {
                if (!made.isFocused() || key == GLFW.GLFW_KEY_ESCAPE) return true;
                if (key == GLFW.GLFW_KEY_ENTER) s.setFocused(null);
                else made.keyPressed(key, scan, mods);
                return false;
            });
            *///?}
        });
    }

    /** Under the item of a slot that matches. */
    public static void slot(Object screen, GuiGraphics ctx, Slot slot) {
        if (screen != on || box == null || box.getValue().isBlank() || !slot.hasItem()) return;
        ChestSearch module = module();
        if (module != null && (matches(slot.getItem(), box.getValue()) || module.inside && inShulker(slot.getItem(), box.getValue()))) ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, module.color);
    }

    /** A click on a slot ends the typing, so the keys work on the chest again. */
    public static void clicked(Object screen) {
        if (screen == on && box != null && box.isFocused()) on.setFocused(null);
    }

    private static boolean inShulker(ItemStack stack, String wanted) {
        var shulker = dev.crystal.client.gui.ContainerTooltip.of(stack);
        return shulker != null && shulker.items().stream().anyMatch(i -> !i.isEmpty() && matches(i, wanted));
    }

    static boolean matches(ItemStack stack, String wanted) {
        String text = wanted.trim().toLowerCase(Locale.ROOT);
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text)
                || BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace('_', ' ').contains(text);
    }

    public static void typeForTest(String text) { if (box != null) box.setValue(text); }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Direkt lostippen", () -> focus, v -> focus = v, false),
                new BooleanSetting("Auch in Shulkern suchen", () -> inside, v -> inside = v, true),
                new ColorSetting("Farbe der Treffer", () -> color, v -> color = v, 0xFFFF6FAE));
    }
}
