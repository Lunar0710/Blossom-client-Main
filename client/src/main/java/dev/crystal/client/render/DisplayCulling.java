package dev.crystal.client.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.Zoom;
import dev.crystal.client.util.OcclusionCuller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.AABB;

/**
 * Leaves out floating texts, items and blocks (displays) that are out of view. Minecraft only does so when the
 * server says how big one is, which hardly any does: every hologram and every name tag a server hangs above its
 * players is drawn in every frame, also those behind you. On a full server that was a quarter of the frame.
 *
 * Those completely behind walls are left out as well, as SmartCulling does with mobs (EntityCulling never does it for
 * displays). Texts a server wants to shine through walls stay.
 *
 * How far a display reaches is measured when it is drawn, and holds until the server changes it.
 */
public final class DisplayCulling {

    /** On every display (MixinDisplay). */
    public interface Sized {
        float blossom$size();
        /** What the size was measured for; another one now means it is no longer true. */
        Object blossom$measured();
        void blossom$measure(Object of, float size);
        float blossom$line();
        void blossom$line(float height);
    }

    /** Texts whose lines are lower than this many pixels can't be read by anyone. */
    private static final double READABLE = 3;
    private static final float BLOCK = 3.5f;

    /** The ids of those left out, while the test asks for them. */
    public static java.util.Set<Integer> skipped;

    private DisplayCulling() {}

    private static Object content(Display display) {
        return display instanceof Display.TextDisplay text ? text.textRenderState()
                : display instanceof Display.ItemDisplay item ? item.itemRenderState() : null;
    }

    public static void measured(Display display, float size, float line) {
        Sized sized = (Sized) display;
        sized.blossom$measure(content(display), size);
        sized.blossom$line(line);
    }

    /** Whether nothing of it can be seen from here. Anything not known for sure counts as seen. */
    public static boolean outOfView(Display display, Frustum frustum, double camX, double camY, double camZ) {
        var state = display.renderState();
        if (state == null || display.isCurrentlyGlowing()) return false;
        float size = BLOCK;
        Sized sized = (Sized) display;
        if (!(display instanceof Display.BlockDisplay)) {
            Object content = content(display);
            if (content == null || sized.blossom$measured() != content) return false;
            size = sized.blossom$size();
        }
        // Halfway between two poses it is never further out than in one of them.
        float moved = 0, scale = 0;
        for (int end = 0; end < 2; end++) {
            var pose = state.transformation().get(end);
            //? if >=26 {
            /*var to = pose.translation(); var by = pose.scale();
            *///?} else {
            var to = pose.getTranslation(); var by = pose.getScale();
            //?}
            moved = Math.max(moved, to.length());
            scale = Math.max(scale, Math.max(Math.abs(by.x()), Math.max(Math.abs(by.y()), Math.abs(by.z()))));
        }
        double reach = moved + scale * size + 0.5 + Math.max(state.shadowRadius().get(0), state.shadowRadius().get(1));
        double x = display.getX(), y = display.getY(), z = display.getZ();
        if (!Double.isFinite(reach)) return false;
        AABB box = new AABB(Math.min(x, display.xo) - reach, Math.min(y, display.yo) - reach, Math.min(z, display.zo) - reach,
                Math.max(x, display.xo) + reach, Math.max(y, display.yo) + reach, Math.max(z, display.zo) + reach);
        boolean out = !frustum.isVisible(box);
        if (!out && display instanceof Display.TextDisplay && sized.blossom$line() > 0) {
            double away = Math.sqrt(display.distanceToSqr(camX, camY, camZ)) - reach;
            out = away > 16 && sized.blossom$line() * scale * pixelsPerBlock() < READABLE * away;
        }
        if (!out && !(display instanceof Display.TextDisplay text && (text.textRenderState().flags() & Display.TextDisplay.FLAG_SEE_THROUGH) != 0))
            out = OcclusionCuller.isDisplayHidden(display.getId(), box, camX, camY, camZ);
        if (out && skipped != null) skipped.add(display.getId());
        return out;
    }

    /** How many pixels high a block one block away is. Infinite while something enlarges the view. */
    private static double pixelsPerBlock() {
        Minecraft mc = Minecraft.getInstance();
        CrystalClient client = CrystalClient.getInstance();
        Zoom zoom = client == null ? null : client.getModuleManager().getEnabled(Zoom.class);
        if (mc.player == null || mc.player.isScoping() || zoom != null && zoom.isZooming()) return Double.POSITIVE_INFINITY;
        return mc.getWindow().getHeight() / (2 * Math.tan(Math.toRadians(mc.options.fov().get()) / 2));
    }
}
