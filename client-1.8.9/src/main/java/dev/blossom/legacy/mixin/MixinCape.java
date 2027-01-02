package dev.blossom.legacy.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.wear.Acting;
import dev.blossom.legacy.wear.Wear;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeFeatureRenderer.class)
public class MixinCape {
    private static final String RENDER = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFFFFFF)V";
    /** How far the cape swings out under wings or a backpack. */
    private boolean blossom$still;

    @Inject(method = RENDER, at = @At("HEAD"))
    private void blossom$look(AbstractClientPlayerEntity player, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) { blossom$still = Wear.coversCape(player); }

    /** An emote bends the back, and the cape hangs from it. */
    @Inject(method = RENDER, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;translate(FFF)V"))
    private void blossom$bend(AbstractClientPlayerEntity player, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) { Acting.bend(player); }

    @Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;rotate(FFFF)V"))
    private void blossom$flat(float angle, float x, float y, float z) {
        if (blossom$still && Math.abs(angle) != 180f) angle = x == 1f ? angle >= 25f ? 31f : Math.min(angle, 6f) : 0f;
        GlStateManager.rotate(angle, x, y, z);
    }
}
