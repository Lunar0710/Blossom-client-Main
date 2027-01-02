package dev.crystal.client.mixin;

import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.5 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.crystal.client.module.render.CrowdBoost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.At;
//?}

/** CrowdBoost: what a far player in a crowd holds isn't even looked up. */
@Mixin(ArmedEntityRenderState.class)
public class MixinCrowdHands {

    //? if >=1.21.5 {
    @WrapOperation(method = "extractArmedEntityRenderState", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForLiving(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private static void blossom$emptyHands(ItemModelResolver resolver, ItemStackRenderState item, ItemStack stack, ItemDisplayContext context,
                                           LivingEntity holder, Operation<Void> original) {
        if (holder instanceof Player && CrowdBoost.hidesItems(Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(holder))) item.clear();
        else original.call(resolver, item, stack, context, holder);
    }
    //?}
}
