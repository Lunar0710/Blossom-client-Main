package dev.crystal.client.emote;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * What some emotes leave in the air: hearts, notes, clouds. Called once per tick for whoever is
 * doing one; everything is placed from where the body faces, as the poses are.
 */
final class EmoteParticles {

    private static final Random RANDOM = new Random();

    private final ClientLevel level;
    private final Vec3 feet, ahead, right;
    private final float t;
    private final boolean walking;

    private EmoteParticles(Player player, float t) {
        this.level = (ClientLevel) player.level();
        this.feet = player.position();
        this.ahead = Vec3.directionFromRotation(0f, player.yBodyRot);
        this.right = ahead.cross(new Vec3(0, 1, 0));
        this.t = t;
        this.walking = player.walkAnimation.isMoving();
    }

    static void tick(Emote emote, Player player, float t) {
        new EmoteParticles(player, t).leave(emote);
    }

    /** The tick that crosses this moment of the emote; ticks are 0.05 s apart. */
    private boolean at(float moment) { return t >= moment && t < moment + 0.05f; }

    private boolean during(float from, float to) { return t >= from && t < to; }

    /** True about this many times a second. */
    private boolean often(float perSecond) { return RANDOM.nextFloat() < perSecond / 20f; }

    private static float some3() { return RANDOM.nextFloat() * 1.6f - 0.8f; }

    private static double some(double range) { return (RANDOM.nextDouble() * 2 - 1) * range; }

    /** At {@code out} blocks in front, {@code side} to the right and {@code up} above the feet, moving the same way. */
    private void put(ParticleOptions kind, double out, double side, double up, double goOut, double goSide, double goUp) {
        Vec3 at = feet.add(ahead.scale(out)).add(right.scale(side)).add(0, up, 0), go = ahead.scale(goOut).add(right.scale(goSide));
        level.addParticle(kind, at.x, at.y, at.z, go.x, goUp, go.z);
    }

    /** At a point of a hand, wherever the emote has it right now; moving as in {@link #put}. */
    private void hand(Emote emote, boolean rightHand, float x, float y, float z, ParticleOptions kind, double goOut, double goSide, double goUp) {
        float[] p = emote.atHand(t, rightHand, x, y, z);
        put(kind, p[2], p[0], p[1], goOut, goSide, goUp);
    }

    private void around(ParticleOptions kind, double up) {
        put(kind, some(0.55), some(0.55), up + some(0.25), 0, 0, 0.02);
    }

    /** A ring of them that grows outwards along the ground, or stands upright in front and flies off. */
    private void ring(ParticleOptions kind, int count, double out, double up, double radius, double speed, boolean upright) {
        for (int i = 0; i < count; i++) {
            double a = i * 2 * Math.PI / count, c = Math.cos(a), s = Math.sin(a);
            if (upright) put(kind, out, c * radius, up + s * radius, speed, c * 0.012, s * 0.012);
            else put(kind, out + c * radius, s * radius, up, c * speed, s * speed, 0);
        }
    }

    private void leave(Emote emote) {
        switch (emote) {
            case TSUNDERE -> {
                if (at(0.4f) || at(2.3f) || at(2.8f)) for (int i = 0; i < 3; i++) put(ParticleTypes.ANGRY_VILLAGER, 0.1 + some(0.2), some(0.45), 2.05 + some(0.12), 0, 0, 0);
                if (at(0.55f)) for (int i = 0; i < 6; i++) put(ParticleTypes.POOF, 0.35, some(0.15), 1.6, 0.06, some(0.05), 0.01);
                if (t > 3.7f && often(9f)) around(ParticleTypes.HEART, 1.95);
            }
            case VAPE -> {
                // A little at the tip while pulling, then the cloud, and three rings to finish.
                if (during(0.5f, 1.7f) && often(8f)) put(ParticleTypes.SMOKE, 0.42, 0.12, 1.6, 0, 0, 0.015);
                if (during(2.2f, 3.7f)) {
                    // No CLOUD: the game lets those sink down onto the player.
                    for (int i = 0; i < 3; i++) put(ParticleTypes.POOF, 0.38, some(0.04), 1.66, 0.14 + RANDOM.nextDouble() * 0.12, some(0.025), 0.02 + some(0.015));
                    if (often(9f)) put(ParticleTypes.CAMPFIRE_COSY_SMOKE, 0.7 + RANDOM.nextDouble() * 0.5, some(0.25), 1.85, 0.015, some(0.006), 0.025);
                }
                if (at(3.8f) || at(4.05f) || at(4.3f)) ring(ParticleTypes.WHITE_SMOKE, 14, 0.42, 1.78, 0.1, 0.13, true);
            }
            case PEACE -> { if (often(4f)) put(ParticleTypes.END_ROD, 0.3, some(0.5), 1.75 + some(0.25), 0, 0, 0.01); }
            case NEKO -> { if (often(2.5f)) around(ParticleTypes.HEART, 1.9); }
            case HEART -> { if (often(6f)) around(ParticleTypes.HEART, 2.0); }
            case KISS -> { if (during(0.95f, 1.6f) && often(14f)) put(ParticleTypes.HEART, 0.5 + (t - 0.95f) * 2.2, some(0.12), 1.65, 0.05, 0, 0.02); }
            case RAGE -> {
                if (often(6f)) put(ParticleTypes.ANGRY_VILLAGER, some(0.25), some(0.45), 1.95 + some(0.15), 0, 0, 0);
                if (often(10f)) put(ParticleTypes.SMOKE, some(0.2), some(0.3), 1.9, 0, 0, 0.05);
            }
            case CRY -> { if (often(16f)) put(ParticleTypes.SPLASH, 0.3, RANDOM.nextBoolean() ? 0.12 : -0.12, 1.55, 0.05, some(0.05), 0.05); }
            case SPRINKLER -> { for (int i = 0; i < 2; i++) { double a = t * 3.2 + some(0.15); put(ParticleTypes.SPLASH, Math.cos(a) * 0.9, Math.sin(a) * 0.9, 1.6, Math.cos(a) * 0.4, Math.sin(a) * 0.4, 0.1); } }
            case SWIM, SURF -> { if (often(12f)) put(ParticleTypes.SPLASH, some(0.7), some(0.6), 0.2 + RANDOM.nextDouble() * 0.6, 0, some(0.2), 0.12); }
            case SCUBA -> { if (often(9f)) put(ParticleTypes.BUBBLE_POP, 0.3, some(0.1), 1.7 + RANDOM.nextDouble() * 0.6, 0, 0, 0.06); }
            case SPARKLER -> {
                for (int i = 0; i < 2; i++) {
                    hand(emote, true, 0, 0.8f, 9, ParticleTypes.ELECTRIC_SPARK, some(0.35), some(0.35), some(0.35));
                    hand(emote, false, 0, 0.8f, 9, ParticleTypes.ELECTRIC_SPARK, some(0.35), some(0.35), some(0.35));
                }
                if (often(12f)) hand(emote, RANDOM.nextBoolean(), 0, 0.8f, 9, ParticleTypes.FIREWORK, some(0.03), some(0.03), some(0.03));
            }
            case FIREWORK -> {
                if (during(1f, 2.6f)) put(ParticleTypes.SMOKE, 0.85, some(0.03), 0.3, some(0.01), some(0.01), 0.02);
                if (during(2.6f, 3.7f)) {
                    double up = 72 * (t - 2.6) * (t - 2.6) * 0.0586;
                    for (int i = 0; i < 2; i++) put(ParticleTypes.FIREWORK, 0.85, 0, 0.2 + up, some(0.03), some(0.03), -0.08);
                    if (up < 0.6) put(ParticleTypes.POOF, 0.85, 0, 0.1, some(0.08), some(0.08), 0.01);
                }
                if (at(3.7f) || at(4.4f) || at(5.2f)) {
                    // Up where the rocket was, then two more a little aside.
                    double out = t < 4 ? 0.85 : 0.85 + some(1.6), side = t < 4 ? 0 : some(2.2), up = 5.3 + some(0.4);
                    for (int i = 0; i < 70; i++) {
                        double a = RANDOM.nextDouble() * 2 * Math.PI, v = some(1), w = Math.sqrt(1 - v * v) * 0.26;
                        put(i % 3 == 0 ? ParticleTypes.END_ROD : i % 3 == 1 ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.FIREWORK, out, side, up, Math.cos(a) * w, Math.sin(a) * w, v * 0.26);
                    }
                }
            }
            case COFFEE -> { if (often(3.5f)) hand(emote, true, some3(), 0.4f, 7, ParticleTypes.WHITE_SMOKE, 0, 0, 0.012); }
            case AURA -> {
                double a = RANDOM.nextDouble() * 2 * Math.PI;
                if (often(16f)) put(ParticleTypes.END_ROD, Math.cos(a) * 0.75, Math.sin(a) * 0.75, 0.1, 0, 0, 0.07 + RANDOM.nextDouble() * 0.05);
                if (often(6f)) put(ParticleTypes.SOUL_FIRE_FLAME, Math.cos(a) * 0.6, Math.sin(a) * 0.6, 0.1, 0, 0, 0.05);
            }
            case KAZOTSKY -> { if (Math.floor(t * 3.4) != Math.floor((t - 0.05) * 3.4)) for (int i = 0; i < 3; i++) put(ParticleTypes.POOF, 0.4, some(0.4), 0.05, 0.05, some(0.05), 0.01); }
            case CHEF_KISS -> {
                if (at(1.35f)) for (int i = 0; i < 9; i++) hand(emote, true, some3(), 0, 0, i < 3 ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, some(0.1), some(0.1), 0.05);
            }
            case PROPOSE -> {
                if (t > 1.2f && often(5f)) hand(emote, true, 1.6f, 0, 6.5f, ParticleTypes.END_ROD, some(0.03), some(0.03), 0.03);
                if (t > 1.2f && often(1.6f)) around(ParticleTypes.HEART, 1.9);
            }
            case SNOWBALL -> {
                if (during(0.35f, 1.5f) && often(14f)) hand(emote, true, 0.6f, -0.9f, 0.8f, ParticleTypes.SNOWFLAKE, some(0.04), some(0.04), -0.02);
                if (at(2.79f)) for (int i = 0; i < 24; i++) put(ParticleTypes.ITEM_SNOWBALL, 6, 0.05 + some(0.1), 0.25, some(0.12), some(0.12), 0.1);
            }
            case UMBRELLA -> {
                // Rain from the edge of the umbrella, all around.
                float[] top = emote.atHand(t, true, 0, 0.8f, 15);
                for (int i = 0; i < 2; i++) {
                    double a = RANDOM.nextDouble() * 2 * Math.PI, wide = 0.63 + RANDOM.nextDouble() * 0.12;
                    put(ParticleTypes.FALLING_WATER, top[2] + Math.cos(a) * wide, top[0] + Math.sin(a) * wide, top[1] - 0.05, 0, 0, 0);
                }
                if (often(10f)) put(ParticleTypes.SPLASH, top[2] + some(0.5), top[0] + some(0.5), top[1] + 0.25, 0, 0, 0.05);
            }
            case MIC_DROP -> { if (at(1.23f)) for (int i = 0; i < 8; i++) put(ParticleTypes.POOF, 0.62, 0.29, 0.06, some(0.09), some(0.09), 0.02); }
            case KARAOKE, VIOLIN, GUITAR, DRUMS, CONDUCTOR, HEADBANG, DISCO, SHUFFLE, CONGA, DANCE -> {
                // A note's first speed is its colour.
                if (often(emote == Emote.DANCE ? 2f : 4f)) {
                    Vec3 at = feet.add(ahead.scale(some(0.6))).add(right.scale(some(0.8)));
                    level.addParticle(ParticleTypes.NOTE, at.x, at.y + 1.9 + some(0.3), at.z, RANDOM.nextInt(24) / 24.0, 0, 0);
                }
            }
            case SNEEZE -> { if (during(1.2f, 1.45f)) for (int i = 0; i < 5; i++) put(ParticleTypes.POOF, 0.35, some(0.05), 1.6, 0.16 + RANDOM.nextDouble() * 0.12, some(0.07), some(0.05)); }
            case SHIVER, SNOW_ANGEL -> { if (often(12f)) put(ParticleTypes.SNOWFLAKE, some(0.9), some(0.9), emote == Emote.SHIVER ? 2.1 : 0.5, 0, 0, -0.02); }
            case SKATE -> { if (often(9f)) put(ParticleTypes.SNOWFLAKE, -0.2, some(0.35), 0.06, -0.05, some(0.04), 0.05); }
            case MEDITATE -> {
                double a = t * 1.8;
                if (often(14f)) put(ParticleTypes.END_ROD, Math.cos(a) * 0.95, Math.sin(a) * 0.95, 0.5 + 0.35 * Math.sin(t), 0, 0, 0.012);
            }
            case ENERGY -> {
                for (int i = 0; i < 2; i++) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.SOUL_FIRE_FLAME, Math.cos(a) * 0.7, Math.sin(a) * 0.7, 0.1, 0, 0, 0.09); }
                if (often(8f)) put(ParticleTypes.ELECTRIC_SPARK, some(0.7), some(0.7), 0.4 + RANDOM.nextDouble() * 1.5, some(0.3), some(0.3), 0.2);
            }
            case SUPERHERO -> { if (at(0.6f)) ring(ParticleTypes.CLOUD, 22, 0, 0.08, 0.35, 0.16, false); }
            case BOWLING -> { if (at(2.85f)) for (int i = 0; i < 26; i++) put(ParticleTypes.FIREWORK, 1.6, some(0.3), 0.9, some(0.18), some(0.18), some(0.18)); }
            case CHEER -> { if (at(0.25f) || at(0.75f) || at(1.25f)) for (int i = 0; i < 10; i++) put(ParticleTypes.FIREWORK, some(0.2), some(0.7), 2.2, some(0.1), some(0.1), 0.06 + RANDOM.nextDouble() * 0.1); }
            case BALLET, CATWALK -> { if (often(7f)) put(ParticleTypes.CHERRY_LEAVES, some(1), some(1), 2.2 + some(0.3), 0, 0, 0); }
            case SAMURAI -> { if (t % 1.2f < 0.05f) put(ParticleTypes.SWEEP_ATTACK, 0.9, 0, 1.1, 0, 0, 0); }
            case BREAKDANCE, HELICOPTER -> { if (often(9f)) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.POOF, Math.cos(a) * 0.6, Math.sin(a) * 0.6, 0.06, Math.cos(a) * 0.08, Math.sin(a) * 0.08, 0.01); } }
            case NINJA -> { if (walking && often(14f)) put(ParticleTypes.POOF, -0.35, some(0.2), 0.08, -0.06, some(0.03), 0.02); }
            case SKIP -> { if (often(6f)) put(ParticleTypes.CHERRY_LEAVES, some(0.8), some(0.8), 2.1 + some(0.3), 0, 0, 0); }
            case SWAGGER -> { if (often(3f)) put(ParticleTypes.END_ROD, some(0.5), some(0.6), 1.2 + some(0.7), 0, 0, 0.01); }
            case STAGGER -> { double a = t * 4; if (often(9f)) put(ParticleTypes.CRIT, Math.cos(a) * 0.45, Math.sin(a) * 0.45, 2.1, 0, 0, 0); }
            case TREX -> {
                if (Math.floor(t * 5.4 / Math.PI) != Math.floor((t - 0.05) * 5.4 / Math.PI)) for (int i = 0; i < 4; i++) put(ParticleTypes.POOF, some(0.3), some(0.3), 0.06, some(0.06), some(0.06), 0.01);
                if (t % 5f > 3.9f && t % 5f < 4.6f) put(ParticleTypes.POOF, 0.6, some(0.08), 1.55, 0.2, some(0.06), some(0.04));
            }
            case ROCKET -> {
                // Two at the feet, two at the hands.
                for (int side = -1; side <= 1; side += 2) {
                    put(ParticleTypes.FLAME, -0.25, side * 0.13, 0.28, -0.02, 0, -0.12);
                    if (often(8f)) put(ParticleTypes.FLAME, -0.1, side * 0.62, 0.95, 0, 0, -0.1);
                    if (often(7f)) put(ParticleTypes.SMOKE, -0.3, side * 0.13, 0.15, -0.03, some(0.02), -0.03);
                }
            }
            default -> {}
        }
    }
}
