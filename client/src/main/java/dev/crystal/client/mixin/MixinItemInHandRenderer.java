package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.HeldItem;
import dev.crystal.client.module.render.Overlays;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HeldItem and Overlays: every item in the hand passes through here before its swing, bow or eating motion. */
@Mixin(ItemInHandRenderer.class)
public class MixinItemInHandRenderer {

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
    }

    /** Overlays: a shield sits lower, so it hides less of what comes at you. */
    @Inject(method = ARM, at = @At("HEAD"), require = 0)
    private void crystal$lowerShield(CallbackInfo ci, @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) PoseStack pose) {
        pose.pushPose();
        Overlays module = stack.is(Items.SHIELD) ? Overlays.active() : null;
        if (module != null) pose.translate(0f, -module.shieldOffset(), 0f);
    }

    @Inject(method = ARM, at = @At("RETURN"), require = 0)
    private void crystal$restoreShield(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
