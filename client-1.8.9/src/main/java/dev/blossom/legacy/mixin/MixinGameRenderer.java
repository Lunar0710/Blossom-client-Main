package dev.blossom.legacy.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Blur;
import dev.blossom.legacy.Skies;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.GameRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Shadow private float fogRed;
    @Shadow private float fogGreen;
    @Shadow private float fogBlue;

    @Inject(method = "renderWorld(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderHand(FI)V"))
    private void blossom$blur(int eye, float delta, long until, CallbackInfo ci) { Blur.draw(delta); }

    @Inject(method = "updateFog(F)V", at = @At("TAIL"))
    private void blossom$haze(float delta, CallbackInfo ci) {
        float[] haze = Blossom.SKIES.haze.on ? Skies.fog() : null;
        if (haze == null) return;
        fogRed = haze[0];
        fogGreen = haze[1];
        fogBlue = haze[2];
        GlStateManager.clearColor(fogRed, fogGreen, fogBlue, 0f);
    }

    /** The hand asks with changing = false and keeps its size. */
    @Inject(method = "getFov(FZ)F", at = @At("RETURN"), cancellable = true)
    private void blossom$zoom(float delta, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (!changing) return;
        float zoom = Blossom.zoom(MinecraftClient.getInstance());
        if (zoom != 1f) cir.setReturnValue(cir.getReturnValueF() / zoom);
    }

    @Inject(method = "bobViewWhenHurt(F)V", at = @At("HEAD"), cancellable = true)
    private void blossom$still(float delta, CallbackInfo ci) {
        if (Blossom.HURT_CAM.enabled && Blossom.HURT_CAM.strength.value <= 0f) ci.cancel();
    }

    /** The turns of the shake, smaller. */
    @Redirect(method = "bobViewWhenHurt(F)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;rotate(FFFF)V"))
    private void blossom$shake(float angle, float x, float y, float z) {
        // Only the tilt itself (around z, below its full 14 degrees); the turns before and after it cancel out.
        GlStateManager.rotate(Blossom.HURT_CAM.enabled && z == 1f && Math.abs(angle) <= 14.01f ? angle * Blossom.HURT_CAM.strength.value / 100f : angle, x, y, z);
    }

    /** The saved brightness stays as it is; only the light sees another one. */
    @Redirect(method = "updateLightmap(F)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/option/GameOptions;gamma:F", opcode = Opcodes.GETFIELD))
    private float blossom$bright(GameOptions options) { return Blossom.FULLBRIGHT.enabled ? 100f : options.gamma; }
}
