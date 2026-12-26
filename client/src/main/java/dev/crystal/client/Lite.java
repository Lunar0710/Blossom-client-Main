package dev.crystal.client;

/**
 * Blossom Lite: the launcher's FPS-first mode (-Dnexora.lite=true). Every module, cosmetic and
 * menu is the same as in full Blossom. What differs is how much is drawn: the launcher turns the
 * picture settings down and adds the performance mods, and here LiteBoost limits crowds of mobs
 * and items (see also MixinLiteItemCount).
 */
public final class Lite {

    public static final boolean ON = Boolean.getBoolean("nexora.lite");

    /** The second step of Lite: still textures, no small plants, glint or needless particles. The frame rate test compares both. */
    public static final boolean MORE = ON && !Boolean.getBoolean("crystal.smoke.oldlite");

    private Lite() {}
}
