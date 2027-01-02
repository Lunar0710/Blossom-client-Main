package dev.crystal.client.render;

import dev.crystal.client.module.render.FastFrames;

/**
 * A particle moves 20 times a second, but Minecraft looks up the light where it is in every frame. With hundreds of
 * frames a second that is the same answer over and over, and it took a tenth of a frame in a busy world. Here it is
 * looked up once per tick (MixinParticleLight), and the list a particle belongs in once per run of equal ones
 * (MixinParticleState). Nothing looks different.
 */
public final class ParticleFrames {

    /** Counts ticks of the particles; starts at 1, so a new particle (0) has no light yet. */
    public static int tick = 1;

    private ParticleFrames() {}

    public static boolean on() { return FastFrames.uses("particles"); }
}
