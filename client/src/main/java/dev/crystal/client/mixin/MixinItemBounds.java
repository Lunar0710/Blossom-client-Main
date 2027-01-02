package dev.crystal.client.mixin;

//? if >=1.21.11 {
import dev.crystal.client.module.render.FastFrames;
import dev.crystal.client.render.ItemBounds;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** The size of a dropped item is worked out once per model, not once per item and frame (ItemBounds). */
//? if >=1.21.11 {
@Mixin(ItemStackRenderState.class)
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
*///?}
public class MixinItemBounds {
    //? if >=1.21.11 {
    @Shadow ItemDisplayContext displayContext;
    @Shadow private int activeLayerCount;
    @Shadow private AABB cachedModelBoundingBox;
    @Shadow private ItemStackRenderState.LayerRenderState[] layers;

    @Inject(method = "getModelBoundingBox", at = @At("HEAD"), cancellable = true)
    private void crystal$known(CallbackInfoReturnable<AABB> cir) {
        if (cachedModelBoundingBox != null || activeLayerCount != 1 || !FastFrames.uses("items")) return;
        AABB box = ItemBounds.of((ItemBounds.Layer) layers[0], displayContext.leftHand());
        if (box == null) return;
        cachedModelBoundingBox = box;
        cir.setReturnValue(box);
    }

    @Inject(method = "getModelBoundingBox", at = @At("TAIL"))
    private void crystal$remember(CallbackInfoReturnable<AABB> cir) {
        if (activeLayerCount == 1 && FastFrames.uses("items")) ItemBounds.remember((ItemBounds.Layer) layers[0], displayContext.leftHand(), cir.getReturnValue());
    }
    //?}
}
