package dev.crystal.client.util;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;

/** How far you have fallen. Up to 1.21.4 only the server counts that for a player, so it is counted here too. */
public final class Fall {

    private static double counted;

    private Fall() {}

    /** Once a tick. */
    public static void tick(LocalPlayer player) {
        if (player == null || player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying || player.hasEffect(MobEffects.SLOW_FALLING) || player.hasEffect(MobEffects.LEVITATION)) {
            counted = 0;
            return;
        }
        double down = player.yo - player.getY();
        // Nobody falls ten blocks in a tick: that was a teleport.
        if (down > 0 && down < 10) counted += down;
    }

    public static double distance(LocalPlayer player) {
        return player.fallDistance > 0 ? player.fallDistance : counted;
    }
}
