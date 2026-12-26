package dev.crystal.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;

/**
 * Particles of a module the player switched on (trail, kill effect, extra hit
 * particles). They show whatever the game's particle setting is, and
 * PerformanceMode and Lite leave their kind alone; how many fit into a tick
 * stays limited.
 */
public final class OwnParticles {

    private static boolean adding;

    private OwnParticles() {}

    /** Whether the particle being made right now is one of ours (MixinParticleEngine). */
    public static boolean adding() { return adding; }

    public static void add(ParticleOptions kind, double x, double y, double z, double vx, double vy, double vz) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        adding = true;
        try {
            level.addAlwaysVisibleParticle(kind, true, x, y, z, vx, vy, vz);
        } finally {
            adding = false;
        }
    }
}
