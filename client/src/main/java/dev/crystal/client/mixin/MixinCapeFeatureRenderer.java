package dev.crystal.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.SkinCompat;
import net.minecraft.resources.Identifier;
import dev.crystal.client.module.render.CapeFlutter;
import dev.crystal.client.render.CosmeticsFeatureRenderer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CapeFlutter's "Wavy Cloth": replaces vanilla's cape — one flat, rigid
 * cuboid — with a subdivided mesh that ripples per-vertex, like real cloth
 * instead of a swinging board. The top (shoulders) barely moves; the bottom
 * hem gets the full ripple, same idea as Feather Client's wavy capes.
 *
 * Cancels the whole vanilla render() before it builds the rigid model, and
 * submits our own mesh instead — same texture, same overall lean/sway from
 * {@link CapeFlutter#apply}, just bent into waves on top of it. When Wavy
 * Cloth is off, this does nothing and vanilla's cape (with the base flutter
 * from {@link MixinPlayerCapeModel}) renders as usual.
 */
@Mixin(CapeLayer.class)
public class MixinCapeFeatureRenderer {

    // Matches vanilla's cape cuboid (10 wide, 16 tall, 1 deep) and its texture
    // layout on the classic 64x32 cape: outer face at (1,1), inner face at
    // (12,1), side edges in the 1px columns next to them, top edge at (1,0),
    // bottom edge at (11,0). The texture is 64 wide but 32 tall (vanilla's
    // cuboid halves its V scale for exactly that reason), so V is in 32nds.
    private static final float CAPE_W = 10f;
    private static final float CAPE_H = 16f;
    private static final float TEX_W = 64f, TEX_H = 32f;
    private static final int COLS = 1, ROWS = 12;
    /** How far (degrees) a cape under wings or a backpack leans off the back. */
    private static final float COVERED_LEAN = 3f;

    //? if >=1.21.9 {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void crystal$wavy(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float f, float g, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void crystal$wavy(PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource buffers, int light, AvatarRenderState state, float f, float g, CallbackInfo ci) {
        SubmitNodeCollector queue = new SubmitNodeCollector(buffers);
    *///?}
        if (state.isInvisible || !state.showCape) return;
        Identifier cape = SkinCompat.capeTexture(state.skin);
        if (cape == null) return;

        CrystalClient client = CrystalClient.getInstance();
        CapeFlutter flutter = client == null ? null : client.getModuleManager().getEnabled(CapeFlutter.class);
        boolean wavy = flutter != null && flutter.isWavyCloth();
        // Under wings or a backpack the cape must bend, which vanilla's board can't.
        boolean covered = CosmeticsFeatureRenderer.coversCape(state);
        if (!wavy && !covered) return; // vanilla renders it, as normal

        // Same base lean/sway MixinPlayerCapeModel would have added, so the
        // whole cape still tips back when falling, sways when turning, etc. —
        // this player's vanilla setAngles() is never called this frame.
        if (flutter != null) flutter.apply(state);

        ci.cancel();

        matrices.pushPose();
        // Same body pose vanilla would use — sneaking, swimming, elytra-flying
        // etc. all already baked in, since this is the shared model the main
        // renderer already posed for this player this frame (the same one
        // CosmeticsFeatureRenderer's wings/backpack anchor to).
        PlayerModel bodyModel = ((CapeLayer) (Object) this).getParentModel();
        bodyModel.body.translateAndRotate(matrices);
        // Over a chestplate, the same step out vanilla takes.
        if (!state.chestEquipment.isEmpty() && !state.chestEquipment.is(net.minecraft.world.item.Items.ELYTRA)) {
            matrices.translate(0f, -0.053125f, 0.06875f);
        }
        // Then the cape's own attachment, same as vanilla: 2 pixels behind the
        // body -> rotateY(180°) -> the lean/sway. applyTransform works in
        // blocks, so the 2px offset is 2/16 here; only the mesh below is in pixels.
        matrices.translate(0f, 0f, 2f / 16f);
        matrices.mulPose(new Quaternionf().rotateY((float) Math.PI));
        float lean = 6f + state.capeLean / 2f + state.capeFlap;
        // Covered, it hangs down the back and only swings out below the hips:
        // the hem ends up as far out as before, so the legs stay clear of it.
        float bend = 0f;
        if (covered) {
            bend = CAPE_H * Mth.sin(Mth.clamp(lean - COVERED_LEAN, 0f, 32f) * (float) (Math.PI / 180.0));
            lean = COVERED_LEAN;
        }
        matrices.mulPose(new Quaternionf()
                .rotateY(-(float) Math.PI)
                .rotateX(lean * (float) (Math.PI / 180.0))
                .rotateZ(state.capeLean2 / 2f * (float) (Math.PI / 180.0))
                .rotateY((180f - state.capeLean2 / 2f) * (float) (Math.PI / 180.0)));
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);

        RenderType layer = RenderTypes.entitySolid(cape);
        // Cloth reacts to movement: standing, it only stirs; walking and
        // sprinting (or falling, which vanilla's lean also reports) make the
        // waves bigger and the hem trail behind. Only the size changes with
        // speed, never the wave's frequency, so the cloth doesn't jump when
        // you start or stop.
        float motion = Mth.clamp(state.walkAnimationSpeed + Math.max(0f, state.capeLean) / 40f, 0f, 1.5f);
        float ripple = wavy ? flutter.getStrength() * (0.25f + 0.6f * motion) : 0f;
        float drag = wavy ? motion * 1.6f : 0f;
        float amplitude = covered ? Math.min(ripple, 0.6f) : ripple;
        float hem = bend;
        float t = wavy ? state.ageInTicks * flutter.getSpeed() * 0.12f : 0f;
        float thickness = wavy ? flutter.getThickness() : 1f;

        queue.submitCustomGeometry(matrices, layer, (entry, vc) ->
                buildMesh(entry, vc, light, amplitude, drag, t, thickness, covered, hem));
        matrices.popPose();
    }

    /** A wavy slab: outer and inner cloth surfaces plus the four edges joining them. */
    // Grid scratch space, reused: meshes are built one at a time on the render
    // thread and emitted before the next starts, so no cape allocates per frame.
    private static final float[][] GRID_X = new float[COLS + 1][ROWS + 1];
    private static final float[][] GRID_Y = new float[COLS + 1][ROWS + 1];
    private static final float[][] GRID_Z = new float[COLS + 1][ROWS + 1];

    private static void buildMesh(PoseStack.Pose entry, VertexConsumer vc, int light, float amplitude, float drag, float t, float thickness, boolean covered, float hem) {
        float[][] px = GRID_X, py = GRID_Y, pz = GRID_Z;
        for (int c = 0; c <= COLS; c++) {
            for (int r = 0; r <= ROWS; r++) {
                float u = c / (float) COLS, v = r / (float) ROWS;
                // Anchored at the shoulders (v=0), full ripple by the hem (v=1).
                // Grows a little faster than v² so the middle already moves.
                // Covered by wings, everything above the hips stays still.
                float low = v * v * v * v;
                float pin = covered ? low : v * (0.35f + 0.65f * v);
                // One wave runs down the cape; the whole width moves as one, only back and forth.
                px[c][r] = -CAPE_W / 2f + u * CAPE_W;
                py[c][r] = v * CAPE_H;
                // Away from the body is negative here: the hem trails back when moving (drag),
                // and the wave only ever lifts the cloth off, never pushes it into the back.
                pz[c][r] = pin * amplitude * (Mth.sin(t - v * 2.6f) - 1f) - (covered ? low : v * v) * drag - low * hem;
            }
        }
        // Outer surface at z = -thickness, inner one at z = 0 (against the back).
        float zo = -thickness;
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                float ua = u(1 + 10f * c / COLS), ub = u(1 + 10f * (c + 1) / COLS);
                float va = v(1 + 16f * r / ROWS), vb = v(1 + 16f * (r + 1) / ROWS);
                quad(entry, vc, light,
                        px[c][r], py[c][r], pz[c][r] + zo, ua, va,
                        px[c + 1][r], py[c + 1][r], pz[c + 1][r] + zo, ub, va,
                        px[c + 1][r + 1], py[c + 1][r + 1], pz[c + 1][r + 1] + zo, ub, vb,
                        px[c][r + 1], py[c][r + 1], pz[c][r + 1] + zo, ua, vb);
                // Inner face: mirrored, like the cuboid's opposite side.
                float ia = u(22 - 10f * c / COLS), ib = u(22 - 10f * (c + 1) / COLS);
                quad(entry, vc, light,
                        px[c][r], py[c][r], pz[c][r], ia, va,
                        px[c + 1][r], py[c + 1][r], pz[c + 1][r], ib, va,
                        px[c + 1][r + 1], py[c + 1][r + 1], pz[c + 1][r + 1], ib, vb,
                        px[c][r + 1], py[c][r + 1], pz[c][r + 1], ia, vb);
            }
        }
        // Side edges (left at column 0, right at column COLS).
        for (int r = 0; r < ROWS; r++) {
            float va = v(1 + 16f * r / ROWS), vb = v(1 + 16f * (r + 1) / ROWS);
            for (int side = 0; side < 2; side++) {
                int c = side == 0 ? 0 : COLS;
                float uIn = u(side == 0 ? 0 : 11), uOut = u(side == 0 ? 1 : 12);
                quad(entry, vc, light,
                        px[c][r], py[c][r], pz[c][r] + zo, uOut, va,
                        px[c][r], py[c][r], pz[c][r], uIn, va,
                        px[c][r + 1], py[c][r + 1], pz[c][r + 1], uIn, vb,
                        px[c][r + 1], py[c][r + 1], pz[c][r + 1] + zo, uOut, vb);
            }
        }
        // Top edge (row 0) and hem (row ROWS).
        for (int c = 0; c < COLS; c++) {
            quad(entry, vc, light,
                    px[c][0], py[c][0], pz[c][0] + zo, u(1 + 10f * c / COLS), v(0),
                    px[c + 1][0], py[c + 1][0], pz[c + 1][0] + zo, u(1 + 10f * (c + 1) / COLS), v(0),
                    px[c + 1][0], py[c + 1][0], pz[c + 1][0], u(1 + 10f * (c + 1) / COLS), v(1),
                    px[c][0], py[c][0], pz[c][0], u(1 + 10f * c / COLS), v(1));
            int r = ROWS;
            quad(entry, vc, light,
                    px[c][r], py[c][r], pz[c][r] + zo, u(11 + 10f * c / COLS), v(0),
                    px[c + 1][r], py[c + 1][r], pz[c + 1][r] + zo, u(11 + 10f * (c + 1) / COLS), v(0),
                    px[c + 1][r], py[c + 1][r], pz[c + 1][r], u(11 + 10f * (c + 1) / COLS), v(1),
                    px[c][r], py[c][r], pz[c][r], u(11 + 10f * c / COLS), v(1));
        }
    }

    private static float u(float texel) { return texel / TEX_W; }
    private static float v(float texel) { return texel / TEX_H; }

    /** One cell, drawn both sides so the cape reads solid from front and back like the vanilla cuboid did. */
    private static void quad(PoseStack.Pose e, VertexConsumer vc, int light,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3,
                             float x4, float y4, float z4, float u4, float v4) {
        float nx = (y2 - y1) * (z3 - z1) - (z2 - z1) * (y3 - y1);
        float ny = (z2 - z1) * (x3 - x1) - (x2 - x1) * (z3 - z1);
        float nz = (x2 - x1) * (y3 - y1) - (y2 - y1) * (x3 - x1);
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1.0e-5f) { nx /= len; ny /= len; nz /= len; }

        vertex(e, vc, x1, y1, z1, u1, v1, light, nx, ny, nz);
        vertex(e, vc, x2, y2, z2, u2, v2, light, nx, ny, nz);
        vertex(e, vc, x3, y3, z3, u3, v3, light, nx, ny, nz);
        vertex(e, vc, x4, y4, z4, u4, v4, light, nx, ny, nz);

        vertex(e, vc, x4, y4, z4, u4, v4, light, -nx, -ny, -nz);
        vertex(e, vc, x3, y3, z3, u3, v3, light, -nx, -ny, -nz);
        vertex(e, vc, x2, y2, z2, u2, v2, light, -nx, -ny, -nz);
        vertex(e, vc, x1, y1, z1, u1, v1, light, -nx, -ny, -nz);
    }

    private static void vertex(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float u, float v,
                               int light, float nx, float ny, float nz) {
        vc.addVertex(e, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, nx, ny, nz);
    }
}
