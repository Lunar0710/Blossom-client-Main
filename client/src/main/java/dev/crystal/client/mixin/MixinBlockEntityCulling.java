package dev.crystal.client.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.21.9 {
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * RenderLimits for block entities: signs, banners and heads beyond their
 * distance are skipped. SmartCulling's hook is MixinSmartCullingBlockEntity.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public class MixinBlockEntityCulling {

    //? if >=26 {
    /*@Inject(method = "tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;Z)Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;",
            at = @At("HEAD"), cancellable = true)
    private void crystal$cull(BlockEntity blockEntity, float partialTick, ModelFeatureRenderer.CrumblingOverlay crumbling,
                              boolean flag, CallbackInfoReturnable<Object> cir) {
        if (crystal$hidden(blockEntity)) cir.setReturnValue(null);
    }
    *///?} else if >=1.21.9 {
    @Inject(method = "tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;",
            at = @At("HEAD"), cancellable = true)
    private void crystal$cull(BlockEntity blockEntity, float partialTick, ModelFeatureRenderer.CrumblingOverlay crumbling,
                              CallbackInfoReturnable<Object> cir) {
        if (crystal$hidden(blockEntity)) cir.setReturnValue(null);
    }
    //?} else {
    /*@Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void crystal$cull(BlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                              CallbackInfo ci) {
        if (crystal$hidden(blockEntity)) ci.cancel();
    }
    *///?}

    private static boolean crystal$hidden(BlockEntity blockEntity) {
        dev.crystal.client.module.render.RenderLimits limits = dev.crystal.client.module.render.RenderLimits.active();
        var player = net.minecraft.client.Minecraft.getInstance().player;
        dev.crystal.client.module.render.AutoFps auto = dev.crystal.client.module.render.AutoFps.working();
        if (limits == null && auto == null || player == null) return false;
        double distance = player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(blockEntity.getBlockPos()));
        return limits != null && limits.hides(blockEntity, distance) || auto != null && auto.hides(blockEntity, distance);
    }
}
