package dev.crystal.client.render;

import java.util.function.Supplier;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * How big an item's model is, once worked out. Minecraft asks for it for every dropped item in every frame
 * and goes through all corners of the model again, though the answer only depends on the model and its pose.
 * Hooked in MixinItemBounds and MixinItemLayer; render thread only.
 */
public final class ItemBounds {

    /** The part of an item's state that decides its size. */
    public interface Layer {
        Supplier<?> crystal$extents();
        Object crystal$transform();
        /** A further pose of its own, or null (26.1 and newer). */
        Matrix4f crystal$local();
    }

    private record Entry(Supplier<?> extents, Object transform, Matrix4f local, boolean left, AABB box) {
        boolean fits(Layer layer, boolean leftHand) {
            return extents == layer.crystal$extents() && transform == layer.crystal$transform() && left == leftHand
                    && (local == null || local.equals(layer.crystal$local()));
        }
    }

    private static final Entry[] KNOWN = new Entry[256];

    private ItemBounds() {}

    private static int slot(Layer layer) {
        int hash = System.identityHashCode(layer.crystal$extents()) * 31 + System.identityHashCode(layer.crystal$transform());
        return (hash ^ hash >>> 12) & KNOWN.length - 1;
    }

    /** The size, or null if this model hasn't been seen (or its place was taken since). */
    public static AABB of(Layer layer, boolean left) {
        Entry entry = KNOWN[slot(layer)];
        return entry != null && entry.fits(layer, left) ? entry.box : null;
    }

    public static void remember(Layer layer, boolean left, AABB box) {
        Matrix4f local = layer.crystal$local();
        KNOWN[slot(layer)] = new Entry(layer.crystal$extents(), layer.crystal$transform(), local == null ? null : new Matrix4f(local), left, box);
    }
}
