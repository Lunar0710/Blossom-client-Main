package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.misc.CustomMainMenu;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * Going from one menu to the next outside a world: every screen there stands
 * on the same moving backdrop, so a new one simply fades in out of it.
 */
public final class MenuSwap {

    private static final float MS = 200f;
    private static Screen shown;
    private static long since;

    private MenuSwap() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            // Also called when the window changes its size; that is no new screen.
            if (screen != shown) {
                // The first menu after loading has an entrance of its own.
                since = shown == null || mc.level != null ? 0 : System.currentTimeMillis();
                shown = screen;
            }
            //? if >=26.4 {
            /*ScreenEvents.afterExtract(screen).register((s, ctx) -> veil(ctx, s));
            *///?} else if >=26 {
            /*ScreenEvents.afterExtract(screen).register((s, ctx, mouseX, mouseY, delta) -> veil(ctx, s));
            *///?} else {
            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> veil(ctx, s));
            //?}
        });
    }

    private static void veil(GuiGraphics ctx, Screen screen) {
        float t = (System.currentTimeMillis() - since) / MS;
        if (t >= 1f || Minecraft.getInstance().level != null) return;
        var menu = CrystalClient.getInstance().getModuleManager().get(CustomMainMenu.class);
        if (menu == null || !menu.isEnabled()) return;
        BlossomBackground.picture(ctx, screen.width, screen.height, (1f - t) * (1f - t));
    }
}
