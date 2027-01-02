package dev.blossom.legacy.wear;

import net.minecraft.world.World;

final class ClientLevel {
    private final World world;

    ClientLevel(World world) { this.world = world; }

    void addParticle(ParticleOptions kind, double x, double y, double z, double vx, double vy, double vz) {
        if (kind.color.length == 3) world.addParticle(kind.type, x, y, z, kind.color[0], kind.color[1], kind.color[2]);
        else world.addParticle(kind.type, x, y, z, vx, vy, vz);
    }
}
