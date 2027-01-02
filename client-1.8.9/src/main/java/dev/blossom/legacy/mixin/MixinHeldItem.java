package dev.blossom.legacy.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.blossom.legacy.Blossom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class MixinHeldItem {
    @Shadow private ItemStack mainHand;
    private float blossom$delta;

    @Inject(method = "renderArmHoldingItem(F)V", at = @At("HEAD"))
    private void blossom$remember(float delta, CallbackInfo ci) { blossom$delta = delta; }

    /** While something is used the game passes 0 here since 1.8; 1.7 kept the arm swinging. */
    @ModifyArg(method = "renderArmHoldingItem(F)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipAndSwingOffset(FF)V"), index = 1)
    private float blossom$swing(float swing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (swing != 0f || !Blossom.OLD_ANIMATIONS.enabled || mainHand == null || mc.player == null || !mc.player.isUsingItem()) return swing;
        UseAction action = mainHand.getUseAction();
        boolean on = action == UseAction.BLOCK ? Blossom.OLD_ANIMATIONS.block.on : action == UseAction.BOW ? Blossom.OLD_ANIMATIONS.bow.on
                : (action == UseAction.EAT || action == UseAction.DRINK) && Blossom.OLD_ANIMATIONS.eat.on;
        return on ? mc.player.getHandSwingProgress(blossom$delta) : swing;
    }

    @Inject(method = "renderFireOverlay(F)V", at = @At("HEAD"), cancellable = true)
    private void blossom$lower(float delta, CallbackInfo ci) {
        if (Blossom.LOW_FIRE.enabled && Blossom.LOW_FIRE.lower.value >= 100f) { ci.cancel(); return; }
        GlStateManager.pushMatrix();
        if (Blossom.LOW_FIRE.enabled) GlStateManager.translate(0f, -0.7f * Blossom.LOW_FIRE.lower.value / 100f, 0f);
    }

    @Inject(method = "renderFireOverlay(F)V", at = @At("TAIL"))
    private void blossom$back(float delta, CallbackInfo ci) { GlStateManager.popMatrix(); }
}
