package dev.crystal.client;

/**
 * Other mods that already do the job of a Blossom module. Such a module stays
 * off for the session, in full Blossom and in Lite: it starts no thread and no
 * listener, its mixins are not applied (see {@link LiteMixinPlugin}), and the
 * menu says which mod took over. Its saved switch and settings are kept, so it
 * comes back as it was once that mod is removed.
 */
public final class ModCompat {

    /**
     * EntityCulling (part of the launcher's performance pack) skips mobs and
     * block entities hidden behind walls. That is SmartCulling's job; running
     * both would do the work twice, each on a thread of its own.
     */
    public static final boolean ENTITY_CULLING = isModLoaded("entityculling");

    /** Dynamic FPS (same pack) lowers the frame rate in the background, as BackgroundFps does. */
    public static final boolean DYNAMIC_FPS = isModLoaded("dynamic_fps");

    /** AppleSkin draws saturation and food values itself; two rims on one bar would be a mess. */
    public static final boolean APPLE_SKIN = isModLoaded("appleskin");

    private ModCompat() {}

    /** The mod that does this module's job in this session, or null. */
    public static String replacedBy(String moduleName) {
        if (ENTITY_CULLING && "SmartCulling".equals(moduleName)) return "EntityCulling";
        if (DYNAMIC_FPS && "BackgroundFps".equals(moduleName)) return "Dynamic FPS";
        if (APPLE_SKIN && "Saturation".equals(moduleName)) return "AppleSkin";
        return null;
    }

    private static boolean isModLoaded(String id) {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
