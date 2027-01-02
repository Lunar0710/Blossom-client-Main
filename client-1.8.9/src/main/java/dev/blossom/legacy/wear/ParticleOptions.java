package dev.blossom.legacy.wear;

import net.minecraft.client.particle.ParticleType;

/** A kind of particle; some of 1.8.9 take a colour where the others have their speed. */
final class ParticleOptions {
    final ParticleType type;
    final double[] color;

    ParticleOptions(ParticleType type, double... color) { this.type = type; this.color = color; }
}
