package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.Lite;
import dev.crystal.client.module.hud.FpsBench;
import dev.crystal.client.module.hud.FrameGraph;
import dev.crystal.client.module.render.FastFrames;
import dev.crystal.client.util.BenchClock;
import net.minecraft.client.Minecraft;

/**
 * Minecraft puts the whole HUD together anew for every frame, hundreds of times a
 * second for something that hardly changes. Here the finished list of what to draw is kept and drawn
 * again until it is 1/45 s old (FastFrames, in Blossom Lite LiteBoost). The world itself is new in every frame.
 *
 * The list is Minecraft's GuiRenderState. It is emptied twice a frame: before the HUD is built
 * and after it was drawn. Leaving out both keeps it, with the letters and item pictures the drawing
 * has already put in, so those steps are left out too. Only with nothing but the HUD on the screen.
 * Hooked in MixinGuiRenderState, MixinGuiRenderer, MixinInGameHud and MixinTextureClose.
 */
public final class HudReuse {

    public static final boolean POSSIBLE = (Lite.MORE || !Lite.ON) && !Boolean.getBoolean("crystal.smoke.oldhud");

    private static boolean drawing, kept, reusing, hudOnly;
    /** A texture was closed since the list was built: it may be in there. */
    private static volatile boolean stale;
    private static long builtAt;
    private static int width, height, scale;

    /** For the picture test, which is too slow to ever draw a HUD twice: hold on to it, and how many frames drew its kept triangles. */
    public static boolean hold;
    public static int keptMeshes;

    private HudReuse() {}

    /** This frame draws the kept list: nothing may be added to it. */
    public static boolean reusing() { return reusing; }

    public static void textureClosed() { stale = true; }

    public static void drawing(boolean now) {
        drawing = now;
        if (!now) reusing = false;
    }

    /** The game is about to empty the list; true to keep it. */
    public static boolean keepsList() {
        if (drawing) {
            kept = POSSIBLE && !stale && (reusing || hudOnly) && onlyHud(Minecraft.getInstance());
            return kept;
        }
        // The one spot every frame passes, whether the HUD is built or not.
        if (BenchClock.COUNT) BenchClock.frame();
        if (!POSSIBLE) return false;

        Minecraft mc = Minecraft.getInstance();
        long interval = hold ? 60_000_000_000L : FastFrames.hudInterval();
        long now = System.nanoTime();
        hudOnly = interval > 0 && onlyHud(mc);
        var window = mc.getWindow();
        boolean same = window.getWidth() == width && window.getHeight() == height && (int) window.getGuiScale() == scale;
        reusing = kept && !stale && hudOnly && same && now - builtAt < interval;
        if (reusing) {
            // They count frames, so they have to see all of them.
            FrameGraph graph = CrystalClient.getInstance().getModuleManager().getEnabled(FrameGraph.class);
            if (graph != null) graph.frame();
            FpsBench bench = CrystalClient.getInstance().getModuleManager().getEnabled(FpsBench.class);
            if (bench != null) bench.frame();
            return true;
        }
        kept = false;
        stale = false;
        builtAt = now;
        width = window.getWidth();
        height = window.getHeight();
        scale = (int) window.getGuiScale();
        return false;
    }

    private static boolean onlyHud(Minecraft mc) {
        return mc.level != null && mc.player != null && mc.screen == null && mc.getOverlay() == null;
    }
}
