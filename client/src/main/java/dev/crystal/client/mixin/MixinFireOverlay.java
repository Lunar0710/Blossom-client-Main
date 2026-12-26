package dev.crystal.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.module.render.Overlays;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Overlays: the fire drawn lower on the screen, the water left out. */
@Mixin(ScreenEffectRenderer.class)
public class MixinFireOverlay {

    @Inject(method = /*? if >=26 {*//*"submitWater"*//*?} else {*/"renderWater"/*?}*/, at = @At("HEAD"), cancellable = true, require = 0)
    private static void crystal$water(CallbackInfo ci) {
        Overlays module = Overlays.active();
        if (module != null && !module.water()) ci.cancel();
    }

    //? if >=26 {
    /*@Inject(method = "submitFire", at = @At("HEAD"))
    private static void crystal$lower(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector queue,
                                      net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
        Overlays module = Overlays.active();
        pose.pushPose();
        if (module != null) pose.translate(0f, -module.fireOffset(), 0f);
    }

    @Inject(method = "submitFire", at = @At("RETURN"))
    private static void crystal$restore(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector queue,
                                        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
        pose.popPose();
    }
    *///?} else if >=1.21.9 {
    @Inject(method = "renderFire", at = @At("HEAD"))
    private static void crystal$lower(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers,
                                      net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
        Overlays module = Overlays.active();
        pose.pushPose();
        if (module != null) pose.translate(0f, -module.fireOffset(), 0f);
    }

    @Inject(method = "renderFire", at = @At("RETURN"))
    private static void crystal$restore(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers,
                                        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, CallbackInfo ci) {
        pose.popPose();
    }
    //?} else {
    /*@Inject(method = "renderFire", at = @At("HEAD"))
    private static void crystal$lower(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, CallbackInfo ci) {
        Overlays module = Overlays.active();
        pose.pushPose();
        if (module != null) pose.translate(0f, -module.fireOffset(), 0f);
    }

    @Inject(method = "renderFire", at = @At("RETURN"))
    private static void crystal$restore(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, CallbackInfo ci) {
        pose.popPose();
    }
    *///?}
}
