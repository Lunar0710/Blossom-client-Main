package dev.crystal.client.mixin;

import dev.crystal.client.render.ParticleFrames;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The light at a particle is looked up once per tick instead of once per frame (ParticleFrames). */
@Mixin(Particle.class)
public class MixinParticleLight {

    @Unique private int blossom$litAt;
    @Unique private int blossom$light;

    //? if >=26 {
    /*@Inject(method = "getLightCoords", at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    //?}
    private void blossom$known(float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (blossom$litAt == ParticleFrames.tick && ParticleFrames.on()) cir.setReturnValue(blossom$light);
    }

    //? if >=26 {
    /*@Inject(method = "getLightCoords", at = @At("RETURN"))
    *///?} else {
    @Inject(method = "getLightColor", at = @At("RETURN"))
    //?}
    private void blossom$remember(float partialTick, CallbackInfoReturnable<Integer> cir) {
        blossom$light = cir.getReturnValueI();
        blossom$litAt = ParticleFrames.tick;
    }
}
