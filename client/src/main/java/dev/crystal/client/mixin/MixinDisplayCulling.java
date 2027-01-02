package dev.crystal.client.mixin;

import dev.crystal.client.render.DisplayCulling;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Displays the server gave no size are drawn wherever they are; those out of view are left out here. */
@Mixin(EntityRenderer.class)
public class MixinDisplayCulling {

    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
    private void blossom$outOfView(Entity entity, Frustum frustum, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Display display && cir.getReturnValueZ() && DisplayCulling.outOfView(display, frustum, camX, camY, camZ)) cir.setReturnValue(false);
    }
}
