package dev.crystal.client.mixin;

import dev.crystal.client.module.render.CrowdBoost;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CrowdBoost: no shadow under far players in a crowd. */
@Mixin(LivingEntityRenderer.class)
public class MixinCrowdShadow {

    @Inject(method = "getShadowRadius(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)F", at = @At("HEAD"), cancellable = true)
    private void blossom$noShadow(LivingEntityRenderState state, CallbackInfoReturnable<Float> cir) {
        if (state instanceof AvatarRenderState && CrowdBoost.hidesShadow(state.distanceToCameraSq)) cir.setReturnValue(0f);
    }
}
