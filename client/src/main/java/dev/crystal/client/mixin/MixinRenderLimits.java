package dev.crystal.client.mixin;

import dev.crystal.client.module.render.RenderLimits;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** RenderLimits (LiteBoost in Blossom Lite) for entities; asked first, before the frustum is. */
@Mixin(EntityRenderer.class)
public class MixinRenderLimits {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void crystal$limit(Entity entity, Frustum frustum, double camX, double camY, double camZ,
                               CallbackInfoReturnable<Boolean> cir) {
        RenderLimits limits = RenderLimits.active();
        if (limits != null && limits.hides(entity, entity.distanceToSqr(camX, camY, camZ))) cir.setReturnValue(false);
    }
}
