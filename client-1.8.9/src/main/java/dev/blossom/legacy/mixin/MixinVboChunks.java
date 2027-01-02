package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Turbo;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.world.AbstractChunkRenderManager;
import net.minecraft.client.render.world.VboChunkRenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VboChunkRenderManager.class)
public abstract class MixinVboChunks extends AbstractChunkRenderManager {
    @Inject(method = "render(Lnet/minecraft/client/render/RenderLayer;)V", at = @At("HEAD"), cancellable = true)
    private void blossom$regions(RenderLayer layer, CallbackInfo ci) {
        if (!Turbo.on() || !field_10667) return;
        ViewAccessor view = (ViewAccessor) this;
        Turbo.draw(helpers, layer, view.blossom$x(), view.blossom$y(), view.blossom$z());
        helpers.clear();
        ci.cancel();
    }
}
