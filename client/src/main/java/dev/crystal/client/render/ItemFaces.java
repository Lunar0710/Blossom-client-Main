package dev.crystal.client.render;

//? if >=1.21.11 {
import dev.crystal.client.module.render.FastFrames;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.rendertype.RenderType;
//? if >=26 {
/*import net.minecraft.client.resources.model.geometry.BakedQuad;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
//?}
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The sides of an item that face away from the camera are never seen: the graphics card throws them away, but only
 * after the processor has worked out and sorted every corner. A sword has over a hundred such narrow sides, so they
 * are left out before that. Only in the world, where the camera sits at the origin of the pose.
 */
public final class ItemFaces {

    /** How far the eye can be from the origin: walking moves it a little (bobView). */
    private static final float SWAY = 0.2f;
    private static final int FEW = 6, MANY = 2048;

    /** Set while the entities and block entities of the world are handed in. */
    private static boolean world;

    private static final Map<BakedQuad, Model> MODELS = new IdentityHashMap<>();
    private static final Matrix4f BACK = new Matrix4f();

    private ItemFaces() {}

    public static void world(boolean on) {
        world = on && FastFrames.uses("faces") && !WorldEffect.shaderPack();
    }

    /** The sides to draw in this pose; the same list if all are needed. */
    public static List<BakedQuad> seen(List<BakedQuad> all, Matrix4f pose, RenderType type) {
        int size = all.size();
        if (!world || size < FEW || !(pose.determinant3x3() > 1e-9f)) return all;
        BakedQuad first = all.get(0), last = all.get(size - 1);
        Model model = MODELS.get(first);
        if (model == null || model.size != size || model.last != last || model.type != type) {
            if (MODELS.size() >= MANY) MODELS.clear();
            MODELS.put(first, model = new Model(all, last, type));
        }
        if (!model.culled) return all;

        // Where the camera is, seen from the model, and how far the sway reaches along each of its axes.
        Matrix4f back = pose.invertAffine(BACK);
        int hidden = model.hidden(0, back.m30(), SWAY * length(back.m00(), back.m10(), back.m20()))
                | model.hidden(1, back.m31(), SWAY * length(back.m01(), back.m11(), back.m21()))
                | model.hidden(2, back.m32(), SWAY * length(back.m02(), back.m12(), back.m22()));
        return hidden == 0 ? all : model.without(hidden);
    }

    private static float length(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }

    private static final class Model {
        final int size;
        final BakedQuad last;
        final RenderType type;
        final boolean culled;
        private final List<BakedQuad> all;
        /** For each quad the side it is on (axis * 2, +1 if it faces the positive way), or -1 for a slanted one. */
        private final byte[] sides;
        /** The camera has to be past this for a side to be hidden in all its quads. */
        private final float[] edge = new float[6];
        private final List<?>[] lists = new List<?>[64];

        Model(List<BakedQuad> quads, BakedQuad last, RenderType type) {
            this.size = quads.size();
            this.last = last;
            this.type = type;
            this.all = List.copyOf(quads);
            this.sides = new byte[size];
            for (int side = 0; side < 6; side++) edge[side] = (side & 1) == 0 ? Float.NEGATIVE_INFINITY : Float.POSITIVE_INFINITY;
            boolean back = true;
            Vector3f across = new Vector3f(), other = new Vector3f();
            for (int i = 0; i < size; i++) {
                BakedQuad quad = all.get(i);
                //? if >=26 {
                /*back &= quad.materialInfo().itemRenderType().pipeline().isCull();
                *///?} else {
                back &= type.pipeline().isCull();
                //?}
                quad.position(2).sub(quad.position(0), across).cross(quad.position(3).sub(quad.position(1), other));
                float whole = across.length();
                sides[i] = -1;
                for (int axis = 0; axis < 3; axis++) {
                    float part = across.get(axis);
                    if (!(whole > 0) || Math.abs(part) < 0.9999f * whole) continue;
                    int side = axis * 2 + (part > 0 ? 1 : 0);
                    sides[i] = (byte) side;
                    for (int corner = 0; corner < 4; corner++) {
                        float at = quad.position(corner).get(axis);
                        edge[side] = (side & 1) == 0 ? Math.max(edge[side], at) : Math.min(edge[side], at);
                    }
                }
            }
            culled = back;
        }

        /** The bit of the side along this axis that the camera can't see, or 0. */
        int hidden(int axis, float camera, float sway) {
            if (camera - sway > edge[axis * 2]) return edge[axis * 2] == Float.NEGATIVE_INFINITY ? 0 : 1 << axis * 2;
            if (camera + sway < edge[axis * 2 + 1]) return edge[axis * 2 + 1] == Float.POSITIVE_INFINITY ? 0 : 2 << axis * 2;
            return 0;
        }

        @SuppressWarnings("unchecked")
        List<BakedQuad> without(int hidden) {
            List<BakedQuad> list = (List<BakedQuad>) lists[hidden];
            if (list != null) return list;
            list = new ArrayList<>(size);
            for (int i = 0; i < size; i++) if (sides[i] < 0 || (hidden >> sides[i] & 1) == 0) list.add(all.get(i));
            lists[hidden] = list;
            return list;
        }
    }
}
//?} else {
/*public final class ItemFaces {}
*///?}
