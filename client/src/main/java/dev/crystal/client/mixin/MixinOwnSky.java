package dev.crystal.client.mixin;

import dev.crystal.client.render.WorldEffect;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sun, moon and stars that Blossom's sky covers completely needn't be drawn first. */
@Mixin(LevelRenderer.class)
public class MixinOwnSky {

    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$covered(CallbackInfo ci) {
        if (WorldEffect.covers()) ci.cancel();
    }
}
