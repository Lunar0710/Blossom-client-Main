package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.HeldItem;
import dev.crystal.client.module.render.OldAnimations;
import dev.crystal.client.module.render.Overlays;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HeldItem, OldAnimations and Overlays: every item in the hand passes through here before its swing, bow or eating motion. */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer {

    //? if >=26 {
    /*private static final String ARM = "submitArmWithItem";
    *///?} else {
    private static final String ARM = "renderArmWithItem";
    //?}

    @Shadow private ItemStack offHandItem;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;

    /** A shield in the other hand while its height is being set; the next tick after that puts the real item back. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void crystal$showShield(CallbackInfo ci) {
        if (!dev.crystal.client.gui.SetupScreen.showsOverlays()) return;
        if (!offHandItem.is(Items.SHIELD)) offHandItem = new ItemStack(Items.SHIELD);
        offHandHeight = oOffHandHeight = 1f;
    }

    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void crystal$heldItem(PoseStack pose, HumanoidArm arm, float equip, CallbackInfo ci) {
        CrystalClient client = CrystalClient.getInstance();
        HeldItem module = client == null ? null : client.getModuleManager().getEnabled(HeldItem.class);
        if (module != null) module.transform(pose, arm);
        OldAnimations old = OldAnimations.active();
        float swing = old == null ? 0f : old.swing(arm);
        if (swing > 0f) applyItemArmAttackTransform(pose, arm, swing);
    }

    @Shadow protected abstract void applyItemArmAttackTransform(PoseStack pose, HumanoidArm arm, float swing);

    /** OldAnimations: the sword held across the view to block. Every item not being used passes here last. */
    @Inject(method = "applyItemArmAttackTransform", at = @At("TAIL"))
    private void crystal$swordBlock(PoseStack pose, HumanoidArm arm, float swing, CallbackInfo ci) {
        OldAnimations old = OldAnimations.active();
        if (old != null) old.blockPose(pose, arm);
    }

    /** OldAnimations: a hit does not make the item sink. */
    //? if >=1.21.11 {
    private static final String COOLDOWN = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F";
    //?} else {
    /*private static final String COOLDOWN = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F";
    *///?}

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = COOLDOWN))
    private float crystal$steadyItem(LocalPlayer player, float ticks) {
        OldAnimations old = OldAnimations.active();
        if (old != null && old.steadyItem()) return 1f;
        //? if >=1.21.11 {
        return player.getItemSwapScale(ticks);
        //?} else {
        /*return player.getAttackStrengthScale(ticks);
        *///?}
    }

    /** Overlays: a shield sits lower, so it hides less of what comes at you. */
    @Inject(method = ARM, at = @At("HEAD"), require = 0)
    private void crystal$lowerShield(CallbackInfo ci, @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) PoseStack pose) {
        pose.pushPose();
        Overlays module = stack.is(Items.SHIELD) ? Overlays.active() : null;
        if (module != null) pose.translate(0f, -module.shieldOffset(), 0f);
        OldAnimations old = OldAnimations.active();
        if (old != null && old.hides(stack)) pose.translate(0f, -50f, 0f);
    }

    @Inject(method = ARM, at = @At("RETURN"), require = 0)
    private void crystal$restoreShield(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
