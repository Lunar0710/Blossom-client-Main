package dev.crystal.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.SkinCompat;
import dev.crystal.client.module.render.Skins3D;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * 3D Skins: the outer skin layer (hat, jacket, sleeves, trousers) with real depth
 * instead of a flat shell.
 *
 * Every painted pixel of an outer-layer face becomes a flat block that stands on
 * the skin below, about half a pixel high. Between two painted pixels there is no
 * wall, so a painted area reads as one piece of cloth with clean edges, and the
 * pixels at a corner reach around it, so no gap opens there. The vanilla flat
 * layer is hidden meanwhile (MixinPlayerEntityModel). Voxel positions come from
 * the same cuboid and UV layout Minecraft's player model uses.
 *
 * Most skins only paint a few outer-layer pixels, so each skin's pixels are
 * read once and only the painted ones are drawn. Drawing all ~1600 voxels
 * per player and letting the shader throw the empty ones away cost about a
 * third of the frame rate with only two players in view.
 */
public class Skins3DFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** One pixel: where it starts on the skin, the directions its texture runs in, its way out, its texel and its neighbours' (-1 past the edge). */
    private record Voxel(float x, float y, float z, int[] a, int[] b, int[] n, int u, int v, int left, int right, int up, int down) {}

    private static final List<Voxel> HAT = cuboid(32, 0, -4, -8, -4, 8, 8, 8);
    private static final List<Voxel> JACKET = cuboid(16, 32, -4, 0, -2, 8, 12, 4);
    private static final List<Voxel> RIGHT_SLEEVE_WIDE = cuboid(40, 32, -3, -2, -2, 4, 12, 4);
    private static final List<Voxel> RIGHT_SLEEVE_SLIM = cuboid(40, 32, -2, -2, -2, 3, 12, 4);
    private static final List<Voxel> LEFT_SLEEVE_WIDE = cuboid(48, 48, -1, -2, -2, 4, 12, 4);
    private static final List<Voxel> LEFT_SLEEVE_SLIM = cuboid(48, 48, -1, -2, -2, 3, 12, 4);
    private static final List<Voxel> RIGHT_PANTS = cuboid(0, 32, -2, 0, -2, 4, 12, 4);
    private static final List<Voxel> LEFT_PANTS = cuboid(0, 48, -2, 0, -2, 4, 12, 4);

    public Skins3DFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
        super(context);
    }

    public static boolean activeFor(AvatarRenderState state) {
        CrystalClient client = CrystalClient.getInstance();
        if (client == null || state.isInvisible) return false;
        Skins3D module = client.getModuleManager().getEnabled(Skins3D.class);
        return module != null && state.distanceToCameraSq <= module.getRangeSquared() && !dev.crystal.client.module.render.CrowdBoost.hidesLayer(state.distanceToCameraSq);
    }

    // Before 1.21.9 layers draw straight into the frame's buffers.
    //? if <1.21.9 {
    /*@Override
    public void render(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                       AvatarRenderState state, float limbAngle, float limbDistance) {
        submit(matrices, new SubmitNodeCollector(buffers), light, state, limbAngle, limbDistance);
    }
    *///?}

    //? if >=1.21.9
    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
        if (!activeFor(state)) return;
        PlayerModel model = getParentModel();
        RenderType layer = RenderTypes.entityCutoutNoCull(SkinCompat.bodyTexture(state.skin));
        boolean slim = SkinCompat.isSlim(state.skin);
        float d = CrystalClient.getInstance().getModuleManager().get(Skins3D.class).getDepth();
        boolean[] mask = paintedPixels(SkinCompat.bodyTexture(state.skin));

        // Not quite the same everywhere: where two parts meet, their surfaces must not lie in one plane.
        if (state.showHat) draw(matrices, queue, layer, light, model.head, HAT, d * 0.6f, mask);
        if (state.showJacket) draw(matrices, queue, layer, light, model.body, JACKET, d * 0.46f, mask);
        if (state.showRightSleeve) draw(matrices, queue, layer, light, model.rightArm, slim ? RIGHT_SLEEVE_SLIM : RIGHT_SLEEVE_WIDE, d * 0.54f, mask);
        if (state.showLeftSleeve) draw(matrices, queue, layer, light, model.leftArm, slim ? LEFT_SLEEVE_SLIM : LEFT_SLEEVE_WIDE, d * 0.54f, mask);
        if (state.showRightPants) draw(matrices, queue, layer, light, model.rightLeg, RIGHT_PANTS, d * 0.5f, mask);
        if (state.showLeftPants) draw(matrices, queue, layer, light, model.leftLeg, LEFT_PANTS, d * 0.48f, mask);
    }

    private static void draw(PoseStack matrices, SubmitNodeCollector queue, RenderType layer, int light,
                             ModelPart part, List<Voxel> voxels, float depth, boolean[] mask) {
        if (!part.visible) return;
        matrices.pushPose();
        part.translateAndRotate(matrices);
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        queue.submitCustomGeometry(matrices, layer, (entry, vc) -> {
            for (Voxel voxel : voxels) {
                if (mask == null || mask[voxel.v * 64 + voxel.u]) block(entry, vc, voxel, depth, light, mask);
            }
        });
        matrices.popPose();
    }

    /** Which of a skin's 64x64 pixels are painted, by skin texture; read once per skin. */
    private static final java.util.Map<net.minecraft.resources.Identifier, boolean[]> MASKS = new java.util.HashMap<>();

    /**
     * The painted pixels of a skin, or null when they can't be read yet (then
     * every voxel is drawn, as before). Downloaded skins keep their pixels in
     * memory; the built-in ones are read from the game's resources.
     */
    private static boolean[] paintedPixels(net.minecraft.resources.Identifier texture) {
        boolean[] cached = MASKS.get(texture);
        if (cached != null) return cached;
        var mc = net.minecraft.client.Minecraft.getInstance();
        com.mojang.blaze3d.platform.NativeImage image = null;
        boolean owned = false;
        try {
            if (mc.getTextureManager().getTexture(texture) instanceof net.minecraft.client.renderer.texture.DynamicTexture dynamic) {
                image = dynamic.getPixels();
            } else {
                var resource = mc.getResourceManager().getResource(texture);
                if (resource.isPresent()) {
                    try (var in = resource.get().open()) {
                        image = com.mojang.blaze3d.platform.NativeImage.read(in);
                        owned = true;
                    }
                }
            }
            if (image == null || image.getWidth() < 64 || image.getHeight() < 64) return null;
            boolean[] mask = new boolean[64 * 64];
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) mask[y * 64 + x] = (image.getPixel(x, y) >>> 24) >= 16;
            }
            if (MASKS.size() > 256) MASKS.clear();
            MASKS.put(texture, mask);
            return mask;
        } catch (Exception e) {
            return null;
        } finally {
            if (owned) image.close();
        }
    }

    /** The pixels of all six faces of an outer-layer cuboid (64x64 skin UVs, see ModelPart.Cuboid). */
    private static List<Voxel> cuboid(int u, int v, float x0, float y0, float z0, int w, int h, int d) {
        List<Voxel> out = new ArrayList<>();
        float x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        int[] right = {1, 0, 0}, left = {-1, 0, 0}, down = {0, 1, 0}, up = {0, -1, 0}, back = {0, 0, 1}, front = {0, 0, -1};
        face(out, x0, y0, z0, right, down, front, u + d, v + d, w, h);
        face(out, x1, y0, z1, left, down, back, u + 2 * d + w, v + d, w, h);
        face(out, x0, y0, z1, front, down, left, u, v + d, d, h);
        face(out, x1, y0, z0, back, down, right, u + d + w, v + d, d, h);
        // Up is the top of the model (-y in model space).
        face(out, x0, y0, z1, right, front, up, u + d, v, w, d);
        face(out, x0, y1, z1, right, front, down, u + d + w, v, w, d);
        return out;
    }

    private static void face(List<Voxel> out, float x, float y, float z, int[] a, int[] b, int[] n, int u, int v, int across, int along) {
        for (int j = 0; j < along; j++) {
            for (int i = 0; i < across; i++) {
                int texel = (v + j) * 64 + u + i;
                out.add(new Voxel(x + a[0] * i + b[0] * j, y + a[1] * i + b[1] * j, z + a[2] * i + b[2] * j, a, b, n, u + i, v + j,
                        i > 0 ? texel - 1 : -1, i < across - 1 ? texel + 1 : -1, j > 0 ? texel - 64 : -1, j < along - 1 ? texel + 64 : -1));
            }
        }
    }

    private static void block(PoseStack.Pose e, VertexConsumer vc, Voxel p, float depth, int light, boolean[] mask) {
        float u = (p.u + 0.5f) / 64f, v = (p.v + 0.5f) / 64f;
        int[] a = p.a, b = p.b, n = p.n;
        // Around the corner: front and back close the sides, top and bottom close all four edges.
        boolean flat = n[1] != 0;
        float a0 = p.left < 0 && (flat || n[2] != 0) ? -depth : 0f, a1 = p.right < 0 && (flat || n[2] != 0) ? 1f + depth : 1f;
        float b0 = p.up < 0 && flat ? -depth : 0f, b1 = p.down < 0 && flat ? 1f + depth : 1f;
        side(e, vc, p, u, v, light, n[0], n[1], n[2], a0, b0, depth, a1, b0, depth, a1, b1, depth, a0, b1, depth);
        if (open(mask, p.left)) side(e, vc, p, u, v, light, -a[0], -a[1], -a[2], a0, b0, 0, a0, b0, depth, a0, b1, depth, a0, b1, 0);
        if (open(mask, p.right)) side(e, vc, p, u, v, light, a[0], a[1], a[2], a1, b0, depth, a1, b0, 0, a1, b1, 0, a1, b1, depth);
        if (open(mask, p.up)) side(e, vc, p, u, v, light, -b[0], -b[1], -b[2], a0, b0, 0, a1, b0, 0, a1, b0, depth, a0, b0, depth);
        if (open(mask, p.down)) side(e, vc, p, u, v, light, b[0], b[1], b[2], a0, b1, depth, a1, b1, depth, a1, b1, 0, a0, b1, 0);
    }

    /** Whether a wall is needed towards that pixel: there is none, or it isn't painted. */
    private static boolean open(boolean[] mask, int texel) {
        return texel < 0 || mask == null || !mask[texel];
    }

    /** A quad given in the pixel's own directions: across, along, out. */
    private static void side(PoseStack.Pose e, VertexConsumer vc, Voxel p, float u, float v, int light, float nx, float ny, float nz,
                             float a1, float b1, float c1, float a2, float b2, float c2, float a3, float b3, float c3, float a4, float b4, float c4) {
        quad(e, vc, u, v, light, nx, ny, nz,
                at(p, 0, a1, b1, c1), at(p, 1, a1, b1, c1), at(p, 2, a1, b1, c1), at(p, 0, a2, b2, c2), at(p, 1, a2, b2, c2), at(p, 2, a2, b2, c2),
                at(p, 0, a3, b3, c3), at(p, 1, a3, b3, c3), at(p, 2, a3, b3, c3), at(p, 0, a4, b4, c4), at(p, 1, a4, b4, c4), at(p, 2, a4, b4, c4));
    }

    private static float at(Voxel p, int axis, float a, float b, float c) {
        return (axis == 0 ? p.x : axis == 1 ? p.y : p.z) + p.a[axis] * a + p.b[axis] * b + p.n[axis] * c;
    }

    private static void quad(PoseStack.Pose e, VertexConsumer vc, float u, float v, int light, float nx, float ny, float nz,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4) {
        vertex(e, vc, x1, y1, z1, u, v, light, nx, ny, nz);
        vertex(e, vc, x2, y2, z2, u, v, light, nx, ny, nz);
        vertex(e, vc, x3, y3, z3, u, v, light, nx, ny, nz);
        vertex(e, vc, x4, y4, z4, u, v, light, nx, ny, nz);
    }

    private static void vertex(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float u, float v, int light,
                               float nx, float ny, float nz) {
        vc.addVertex(e, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, nx, ny, nz);
    }
}
