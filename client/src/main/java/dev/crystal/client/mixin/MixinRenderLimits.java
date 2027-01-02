package dev.crystal.client.mixin;

import dev.crystal.client.module.render.AutoFps;
import dev.crystal.client.module.render.RenderLimits;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ItemPiles and RenderLimits (LiteBoost in Blossom Lite) for entities; asked first, before the frustum is. */
@Mixin(EntityRenderer.class)
public class MixinRenderLimits {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void crystal$limit(Entity entity, Frustum frustum, double camX, double camY, double camZ,
                               CallbackInfoReturnable<Boolean> cir) {
        if (dev.crystal.client.module.render.ItemPiles.hides(entity)) { cir.setReturnValue(false); return; }
        RenderLimits limits = RenderLimits.active();
        AutoFps auto = AutoFps.working();
        if (limits == null && auto == null) return;
        double distance = entity.distanceToSqr(camX, camY, camZ);
        if (limits != null && limits.hides(entity, distance) || auto != null && auto.hides(entity, distance)) cir.setReturnValue(false);
    }
}
