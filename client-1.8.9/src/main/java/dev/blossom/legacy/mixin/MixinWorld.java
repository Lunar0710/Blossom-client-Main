package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time and weather as only you see them. The own server's world is a World too and stays as it is. */
@Mixin(World.class)
public class MixinWorld {
    @Shadow @Final public boolean isClient;

    @Inject(method = "getSkyAngle(F)F", at = @At("RETURN"), cancellable = true)
    private void blossom$time(float delta, CallbackInfoReturnable<Float> cir) {
        // The Nether and the End have a sky that stands still.
        if (isClient && Blossom.TIME.enabled && ((World) (Object) this).dimension.getType() == 0) cir.setReturnValue(Blossom.TIME.angle());
    }

    @Inject(method = "getRainGradient(F)F", at = @At("RETURN"), cancellable = true)
    private void blossom$rain(float delta, CallbackInfoReturnable<Float> cir) { if (isClient && Blossom.WEATHER.enabled) cir.setReturnValue(0f); }

    @Inject(method = "getThunderGradient(F)F", at = @At("RETURN"), cancellable = true)
    private void blossom$thunder(float delta, CallbackInfoReturnable<Float> cir) { if (isClient && Blossom.WEATHER.enabled) cir.setReturnValue(0f); }
}
