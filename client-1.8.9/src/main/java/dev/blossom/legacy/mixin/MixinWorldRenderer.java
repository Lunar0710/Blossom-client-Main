package dev.blossom.legacy.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Skies;
import dev.blossom.legacy.Turbo;
import net.minecraft.client.render.CameraView;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldRenderer.class)
public class MixinWorldRenderer {
    @Inject(method = "renderSky(FI)V", at = @At("HEAD"), cancellable = true)
    private void blossom$noSky(float delta, int eye, CallbackInfo ci) { if (Skies.on()) ci.cancel(); }

    @Inject(method = "renderClouds(FI)V", at = @At("HEAD"), cancellable = true)
    private void blossom$noClouds(float delta, int eye, CallbackInfo ci) { if (Blossom.SKIES.clouds.on && Skies.on()) ci.cancel(); }

    /** The ground is there by now: only what it leaves open is painted. */
    @Inject(method = "renderEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/CameraView;F)V", at = @At("HEAD"))
    private void blossom$sky(Entity eye, CameraView view, float delta, CallbackInfo ci) { Skies.draw(); }

    private static final String LAYER = "renderLayer(Lnet/minecraft/client/render/RenderLayer;DILnet/minecraft/entity/Entity;)I";

    @Inject(method = LAYER, at = @At("HEAD"))
    private void blossom$before(CallbackInfoReturnable<Integer> cir) { Turbo.time(true); }

    @Inject(method = LAYER, at = @At("RETURN"))
    private void blossom$after(CallbackInfoReturnable<Integer> cir) { Turbo.time(false); }

    private static final String OUTLINE = "drawBlockOutline(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/hit/BlockHitResult;IF)V";

    @Redirect(method = OUTLINE, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;color(FFFF)V"))
    private void blossom$color(float r, float g, float b, float a) {
        if (!Blossom.OUTLINE.enabled) { GlStateManager.color(r, g, b, a); return; }
        int color = Blossom.OUTLINE.color.value;
        GlStateManager.color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, Blossom.OUTLINE.strength.value / 100f);
    }

    @Redirect(method = OUTLINE, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glLineWidth(F)V", remap = false))
    private void blossom$width(float width) { GL11.glLineWidth(Blossom.OUTLINE.enabled ? Blossom.OUTLINE.width.value : width); }
}
