package dev.blossom.legacy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Hits in a row without being hit, and how far away the last one was. A hit counts once the target really turns red. */
public final class Combo {
    private static LivingEntity target;
    private static int waiting, count, ownHurt;
    private static long last, reachedAt;
    private static float reach;

    private Combo() { }

    public static void attacked(Entity entity) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.result != null && mc.result.entity == entity && mc.player != null) {
            reach = (float) mc.result.pos.distanceTo(mc.player.getCameraPosVec(1f));
            reachedAt = System.currentTimeMillis();
        }
        if (!(entity instanceof LivingEntity)) return;
        LivingEntity living = (LivingEntity) entity;
        // Still red from the hit before: this one does nothing.
        if (living.hurtTime > 0) return;
        target = living;
        waiting = 20;
    }

    static void tick(MinecraftClient mc) {
        if (mc.player.hurtTime > ownHurt) count = 0;
        ownHurt = mc.player.hurtTime;
        if (waiting > 0) {
            waiting--;
            if (target.hurtTime > 0) {
                count++;
                last = System.currentTimeMillis();
                waiting = 0;
            }
        }
        if (waiting == 0) target = null;
    }

    public static int count() { return System.currentTimeMillis() - last > 3000 ? count = 0 : count; }

    /** -1 when there was no hit lately. */
    static float reach() { return System.currentTimeMillis() - reachedAt > 3000 ? -1f : reach; }
}
