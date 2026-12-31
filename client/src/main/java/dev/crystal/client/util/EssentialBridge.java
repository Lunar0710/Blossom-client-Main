package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;

import java.util.List;

/**
 * Essential puts its buttons only into the game's own pause menu, so Blossom's shows
 * entries of its own for them. Each does what Essential's key for the same thing does.
 */
public final class EssentialBridge {

    private EssentialBridge() {}

    public static final String FRIENDS = "ESSENTIAL_FRIENDS", WARDROBE = "COSMETIC_STUDIO", SCREENSHOTS = "SCREENSHOT_MANAGER", INVITE = "INVITE_FRIENDS";

    private static boolean looked;
    private static List<?> binds = List.of();

    /** Whether Essential is there and has this function switched on. */
    public static boolean has(String id) { return action(id) != null; }

    /** Runs it; Essential only listens while no other screen is open, so ours has to be closed before. */
    public static void run(String id) {
        Runnable action = action(id);
        if (action == null) return;
        try {
            action.run();
        } catch (Throwable t) {
            CrystalClient.LOGGER.warn("[Blossom] Essential did not open {}", id, t);
        }
    }

    private static Runnable action(String id) {
        try {
            if (!looked) {
                looked = true;
                Class<?> type = Class.forName("gg.essential.key.EssentialKeybinding", false, EssentialBridge.class.getClassLoader());
                binds = (List<?>) type.getField("ALL_BINDS").get(null);
            }
            for (Object bind : binds) {
                var name = bind.getClass().getDeclaredField("keyId");
                name.setAccessible(true);
                if (!id.equals(name.get(bind))) continue;
                // Essential takes the keys of functions away that are off in its settings.
                if (!(boolean) bind.getClass().getMethod("isRegisteredWithMinecraft").invoke(bind)) return null;
                var press = bind.getClass().getDeclaredField("onInitialPress");
                press.setAccessible(true);
                return (Runnable) press.get(bind);
            }
        } catch (ClassNotFoundException e) {
            // Not installed.
        } catch (Throwable t) {
            binds = List.of();
            CrystalClient.LOGGER.warn("[Blossom] This Essential version is not known, its buttons are under Original", t);
        }
        return null;
    }
}
