package dev.crystal.client.mixin;

import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blossom Lite only: a dropped stack is drawn as one item instead of up to five on top of each other. */
@Mixin(ItemClusterRenderState.class)
public class MixinLiteItemCount {

    @Inject(method = "getRenderedAmount", at = @At("HEAD"), cancellable = true)
    private static void crystal$one(int count, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(1);
    }
}
