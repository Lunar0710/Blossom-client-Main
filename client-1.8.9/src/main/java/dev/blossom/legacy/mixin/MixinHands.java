package dev.blossom.legacy.mixin;

import dev.blossom.legacy.wear.Acting;
import net.minecraft.client.render.entity.feature.HeldItemRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The item in the hand is put away while an emote has something of its own there. */
@Mixin(HeldItemRenderer.class)
public class MixinHands {
    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void blossom$putAway(LivingEntity who, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) { if (Acting.handsFull(who)) ci.cancel(); }
}
