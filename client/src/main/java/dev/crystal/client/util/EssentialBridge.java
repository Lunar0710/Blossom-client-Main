package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import net.minecraft.client.gui.screens.Screen;

/**
 * Essential puts its sidebar (friends, wardrobe, pictures, invite) only next to the game's own
 * pause menu. This asks Essential to put the same one next to Blossom's.
 */
public final class EssentialBridge {

    private EssentialBridge() {}

    private static boolean unknown;
    /** Essential's PauseMenuDisplay, one of our own: the one it uses itself only follows vanilla's menus. */
    private static Object sidebar;

    /** Essential itself leaves the sidebar out when its menu layout is switched off. Safe to call again after a resize. */
    public static void showSidebar(Screen screen) {
        hideSidebar();
        if (unknown) return;
        try {
            if (sidebar == null) sidebar = Class.forName("gg.essential.handlers.PauseMenuDisplay").getConstructor().newInstance();
            var show = sidebar.getClass().getDeclaredMethod("initContent", Screen.class);
            show.setAccessible(true);
            show.invoke(sidebar, screen);
            CrystalClient.LOGGER.info("[Blossom] Essential's sidebar is shown");
        } catch (ClassNotFoundException e) {
            // Not installed.
            unknown = true;
        } catch (Throwable t) {
            unknown = true;
            CrystalClient.LOGGER.warn("[Blossom] This Essential version is not known, its buttons are under Original", t);
        }
    }

    public static void hideSidebar() {
        if (sidebar == null) return;
        try {
            sidebar.getClass().getMethod("refresh").invoke(sidebar);
        } catch (Throwable t) {
            CrystalClient.LOGGER.warn("[Blossom] Essential's sidebar did not close", t);
        }
    }
}
