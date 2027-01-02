package dev.crystal.client.mixin;

import dev.crystal.client.module.player.TotemPops;
import dev.crystal.client.module.render.AutoFps;
import dev.crystal.client.module.render.LiteBoost;
import dev.crystal.client.module.render.ParticleChanger;
import dev.crystal.client.module.render.PerformanceMode;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PerformanceMode's and LiteBoost's particle limits, and the sizes from
 * ParticleChanger and TotemPops. createParticle is where the world asks
 * for a particle by type and position, so kinds and distance are filtered
 * there; add is where every particle ends up, including block-break ones
 * made directly, so the per-tick budget is kept there. Both signatures are
 * the same from 1.21.4 to 26.2.
 */
@Mixin(ParticleEngine.class)
public class MixinParticleEngine {

    /** A spark or flash that is not wanted: it is made, but not added. */
    @Unique private boolean crystal$leaveOut;

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void crystal$filter(ParticleOptions options, double x, double y, double z,
                                double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        crystal$leaveOut = false;
        if (!crystal$unwanted(options, x, y, z)) return;
        // A rocket colours its sparks and its flash right after asking for them: without one the game crashes.
        if (options.getType() == ParticleTypes.FIREWORK || options.getType() == ParticleTypes.FLASH) crystal$leaveOut = true;
        else cir.setReturnValue(null);
    }

    @Unique
    private static boolean crystal$unwanted(ParticleOptions options, double x, double y, double z) {
        if (!dev.crystal.client.util.OwnParticles.adding()) {
            PerformanceMode perf = PerformanceMode.active();
            if (perf != null && perf.blocks(options, x, y, z)) return true;
            LiteBoost lite = LiteBoost.on();
            if (lite != null && lite.blocks(options, x, y, z)) return true;
            AutoFps auto = AutoFps.working();
            if (auto != null && auto.blocks(options)) return true;
        }
        ParticleChanger changer = ParticleChanger.active();
        if (changer != null && changer.hides(options.getType())) return true;
        return options.getType() == ParticleTypes.TOTEM_OF_UNDYING && TotemPops.skipsParticle();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void crystal$tick(CallbackInfo ci) { dev.crystal.client.render.ParticleFrames.tick++; }

    @Inject(method = "createParticle", at = @At("RETURN"))
    private void crystal$size(ParticleOptions options, double x, double y, double z,
                              double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (!(cir.getReturnValue() instanceof SingleQuadParticle quad)) return;
        ParticleChanger changer = ParticleChanger.active();
        float scale = changer == null ? 1f : changer.scale(options.getType());
        if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING) scale *= TotemPops.particleScale();
        if (scale != 1f) quad.scale(scale);
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void crystal$budget(Particle particle, CallbackInfo ci) {
        if (crystal$leaveOut) {
            crystal$leaveOut = false;
            ci.cancel();
            return;
        }
        if (dev.crystal.client.Afk.on) { ci.cancel(); return; }
        // What a module of yours draws is wanted, and it is only a few.
        if (dev.crystal.client.util.OwnParticles.adding()) return;
        PerformanceMode perf = PerformanceMode.active();
        if (perf != null && !perf.admits(particle)) ci.cancel();
        LiteBoost lite = LiteBoost.on();
        if (lite != null && !lite.admits(particle)) ci.cancel();
        AutoFps auto = AutoFps.working();
        if (auto != null && !auto.admits()) ci.cancel();
    }
}
