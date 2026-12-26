package dev.crystal.client;

/**
 * AFK instance (launcher switch, -Dblossom.afk=true): the game stays connected and ticking and
 * does as little else as it can. No world, HUD, sound, particles or light, five frames a second, two chunks.
 * Nothing is written to the options, which other instances share.
 */
public final class Afk {

    public static boolean on = Boolean.getBoolean("blossom.afk");

    private Afk() {}
}
