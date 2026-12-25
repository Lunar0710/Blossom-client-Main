package dev.crystal.client.module.render;

/**
 * Blossom Lite's own render limits: tighter than RenderLimits and on from the
 * start. A module of its own, so its values and the ones of full Blossom don't
 * overwrite each other in the shared settings file.
 */
public class LiteBoost extends RenderLimits {

    public LiteBoost() {
        super("LiteBoost", "Zeichnet in großen Gruppen nur die nächsten Mobs und Items. Spieler sind immer zu sehen");
        items = 24f;
        orbs = 12f;
        decorations = 32f;
        signs = 24f;
        maxItems = 60f;
        maxMobs = 40f;
        // The frame rate test compares with and without it.
        if (!Boolean.getBoolean("crystal.smoke.noboost")) setEnabled(true);
    }
}
