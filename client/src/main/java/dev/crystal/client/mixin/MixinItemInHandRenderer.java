package dev.crystal.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.HeldItem;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HeldItem: every item in the hand passes through here before its swing, bow or eating motion. */
@Mixin(ItemInHandRenderer.class)
public class MixinItemInHandRenderer {

    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void crystal$heldItem(PoseStack pose, HumanoidArm arm, float equip, CallbackInfo ci) {
        CrystalClient client = CrystalClient.getInstance();
        HeldItem module = client == null ? null : client.getModuleManager().getEnabled(HeldItem.class);
        if (module != null) module.transform(pose, arm);
    }
}
