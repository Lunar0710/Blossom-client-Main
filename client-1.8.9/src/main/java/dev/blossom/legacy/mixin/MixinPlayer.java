package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class MixinPlayer {
    /** The mapping calls the cape "skin" here and the skin "cape": this one is the cape's. */
    @Inject(method = "getSkinId()Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private void blossom$cape(CallbackInfoReturnable<net.minecraft.util.Identifier> cir) {
        if ((Object) this != net.minecraft.client.MinecraftClient.getInstance().player) return;
        net.minecraft.util.Identifier own = dev.blossom.legacy.wear.Wear.cape();
        if (own != null) cir.setReturnValue(own);
    }

    /** How much wider the view gets by speed, and narrower by a drawn bow. */
    @Inject(method = "getSpeed()F", at = @At("HEAD"), cancellable = true)
    private void blossom$steady(CallbackInfoReturnable<Float> cir) {
        if (!Blossom.FOV.enabled) return;
        AbstractClientPlayerEntity me = (AbstractClientPlayerEntity) (Object) this;
        float view = 1f;
        if (Blossom.FOV.bow.on && me.isUsingItem() && me.getUsedItem() != null && me.getUsedItem().getItem() == Items.BOW) {
            float drawn = Math.min(1f, me.getItemUseTicks() / 20f);
            view *= 1f - drawn * drawn * 0.15f;
        }
        cir.setReturnValue(view);
    }
}
