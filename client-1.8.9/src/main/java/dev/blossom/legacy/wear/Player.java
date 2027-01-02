package dev.blossom.legacy.wear;

import net.minecraft.entity.player.PlayerEntity;

/** A player as the shared EmoteParticles sees one. */
final class Player {
    static final class Walk {
        private final boolean moving;
        Walk(boolean moving) { this.moving = moving; }
        boolean isMoving() { return moving; }
    }

    private final PlayerEntity real;
    final float yBodyRot;
    final Walk walkAnimation;

    Player(PlayerEntity real) {
        this.real = real;
        yBodyRot = real.bodyYaw;
        walkAnimation = new Walk(Math.abs(real.x - real.prevX) + Math.abs(real.z - real.prevZ) > 0.01);
    }

    ClientLevel level() { return new ClientLevel(real.world); }
    Vec3 position() { return new Vec3(real.x, real.y, real.z); }
}
