package dev.crystal.client.mixin;

import dev.crystal.client.module.render.Lighting;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Without light (Lite, performance mode): everything is fully bright, so chunks need no new picture when only their light changed. */
@Mixin(ClientChunkCache.class)
public class MixinLightRebuild {

    @Inject(method = "onLightUpdate", at = @At("HEAD"), cancellable = true)
    private void crystal$keepPicture(LightLayer layer, SectionPos pos, CallbackInfo ci) {
        if (Lighting.lightsOut()) ci.cancel();
    }
}
