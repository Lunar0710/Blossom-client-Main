package dev.blossom.legacy.wear;

import com.mojang.blaze3d.platform.GlStateManager;

/** The newer game's matrices, straight on OpenGL's own. */
final class PoseStack {
    static final PoseStack GL = new PoseStack();

    private PoseStack() { }

    void translate(float x, float y, float z) { GlStateManager.translate(x, y, z); }
    void scale(float x, float y, float z) { GlStateManager.scale(x, y, z); }
    void mulPose(Axis.Turn turn) { GlStateManager.rotate(turn.radians * 57.29578f, turn.axis.x, turn.axis.y, turn.axis.z); }
}
