package dev.crystal.client.mixin;

import dev.crystal.client.render.DisplayCulling;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** How big a floating item is (DisplayCulling). Before 1.21.8 an item can't be asked for its size: those stay as they are. */
@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$ItemDisplayRenderer")
public class MixinItemDisplayRenderer {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;F)V", at = @At("TAIL"))
    private void blossom$measure(Display.ItemDisplay display, ItemDisplayEntityRenderState state, float partial, CallbackInfo ci) {
        //? if >=1.21.8 {
        if (((DisplayCulling.Sized) display).blossom$measured() == display.itemRenderState()) return;
        var box = state.item.getModelBoundingBox();
        double x = Math.max(Math.abs(box.minX), Math.abs(box.maxX)), y = Math.max(Math.abs(box.minY), Math.abs(box.maxY)), z = Math.max(Math.abs(box.minZ), Math.abs(box.maxZ));
        // A little more, for models that move.
        DisplayCulling.measured(display, state.item.isEmpty() ? 1f : (float) Math.sqrt(x * x + y * y + z * z) * 1.5f, 0);
        //?}
    }
}
