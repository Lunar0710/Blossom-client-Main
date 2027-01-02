package dev.crystal.client;

import net.minecraft.client.Minecraft;

/**
 * AFK instance (launcher switch, -Dblossom.afk=true): the game stays connected and ticking and
 * does as little else as it can. No world, HUD, sound, particles or light, five frames a second, two chunks.
 * Full AFK (-Dblossom.afk=full) goes on: no pictures at all while nobody uses a menu, and only what
 * is close to you moves. Nothing is written to the options, which other instances share.
 */
public final class Afk {

    public static boolean on = on(System.getProperty("blossom.afk"));
    public static boolean full = "full".equals(System.getProperty("blossom.afk"));
    /** Frames left out so far, for the test. */
    public static int rested;

    private static int last, drawn;

    private Afk() {}

    private static boolean on(String mode) { return "true".equals(mode) || "full".equals(mode); }

    /** Asked once at the start of each frame: whether it stays undrawn. The window keeps the last one. */
    public static boolean rests() {
        if (!full) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getOverlay() != null || mc.screen != null && mc.isWindowActive()) {
            drawn = 0;
            return false;
        }
        // Something about the window changed: a few frames, so that it shows what is going on.
        int now = java.util.Objects.hash(mc.isWindowActive(), mc.getWindow().getWidth(), mc.getWindow().getHeight(), System.identityHashCode(mc.screen));
        if (now != last) { last = now; drawn = 0; }
        if (drawn < 3) { drawn++; return false; }
        rested++;
        return true;
    }
}
