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
 *
 * Also compiled into the 1.8.9 client (client-1.8.9/build.gradle), so only syntax of Java 8 here.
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
            case TSUNDERE: {
                if (at(0.4f) || at(2.3f) || at(2.8f)) for (int i = 0; i < 3; i++) put(ParticleTypes.ANGRY_VILLAGER, 0.1 + some(0.2), some(0.45), 2.05 + some(0.12), 0, 0, 0);
                if (at(0.55f)) for (int i = 0; i < 6; i++) put(ParticleTypes.POOF, 0.35, some(0.15), 1.6, 0.06, some(0.05), 0.01);
                if (t > 3.7f && often(9f)) around(ParticleTypes.HEART, 1.95);
                break;
            }
            case BLOOM: {
                if (at(1.15f)) ring(ParticleTypes.POOF, 16, 0, 0.1, 0.4, 0.14, false);
                if (during(1.1f, 1.5f)) for (int i = 0; i < 5; i++) put(ParticleTypes.CHERRY_LEAVES, some(0.9), some(0.9), 2.3 + some(0.4), 0, 0, 0);
                if (during(1.5f, 5.4f) && often(13f)) put(ParticleTypes.CHERRY_LEAVES, some(1.5), some(1.5), 2.4 + some(0.5), 0, 0, 0);
                if (during(1.3f, 5.2f) && often(6f)) put(ParticleTypes.END_ROD, some(1.1), some(1.1), 0.3, 0, 0, 0.035);
                break;
            }
            case VAPE: {
                // A little at the tip while pulling, then the cloud, and three rings to finish.
                if (during(0.5f, 1.7f) && often(8f)) put(ParticleTypes.SMOKE, 0.42, 0.12, 1.6, 0, 0, 0.015);
                if (during(2.2f, 3.7f)) {
                    // No CLOUD: the game lets those sink down onto the player.
                    for (int i = 0; i < 3; i++) put(ParticleTypes.POOF, 0.38, some(0.04), 1.66, 0.14 + RANDOM.nextDouble() * 0.12, some(0.025), 0.02 + some(0.015));
                    if (often(9f)) put(ParticleTypes.CAMPFIRE_COSY_SMOKE, 0.7 + RANDOM.nextDouble() * 0.5, some(0.25), 1.85, 0.015, some(0.006), 0.025);
                }
                if (at(3.8f) || at(4.05f) || at(4.3f)) ring(ParticleTypes.WHITE_SMOKE, 14, 0.42, 1.78, 0.1, 0.13, true);
                break;
            }
            case PEACE: { if (often(4f)) put(ParticleTypes.END_ROD, 0.3, some(0.5), 1.75 + some(0.25), 0, 0, 0.01); break; }
            case NEKO: { if (often(2.5f)) around(ParticleTypes.HEART, 1.9); break; }
            case HEART: { if (often(6f)) around(ParticleTypes.HEART, 2.0); break; }
            case KISS: { if (during(0.95f, 1.6f) && often(14f)) put(ParticleTypes.HEART, 0.5 + (t - 0.95f) * 2.2, some(0.12), 1.65, 0.05, 0, 0.02); break; }
            case RAGE: {
                if (often(6f)) put(ParticleTypes.ANGRY_VILLAGER, some(0.25), some(0.45), 1.95 + some(0.15), 0, 0, 0);
                if (often(10f)) put(ParticleTypes.SMOKE, some(0.2), some(0.3), 1.9, 0, 0, 0.05);
                break;
            }
            case CRY: { if (often(16f)) put(ParticleTypes.SPLASH, 0.3, RANDOM.nextBoolean() ? 0.12 : -0.12, 1.55, 0.05, some(0.05), 0.05); break; }
            case SPRINKLER: { for (int i = 0; i < 2; i++) { double a = t * 3.2 + some(0.15); put(ParticleTypes.SPLASH, Math.cos(a) * 0.9, Math.sin(a) * 0.9, 1.6, Math.cos(a) * 0.4, Math.sin(a) * 0.4, 0.1); } break; }
            case SWIM: case SURF: { if (often(12f)) put(ParticleTypes.SPLASH, some(0.7), some(0.6), 0.2 + RANDOM.nextDouble() * 0.6, 0, some(0.2), 0.12); break; }
            case SCUBA: { if (often(9f)) put(ParticleTypes.BUBBLE_POP, 0.3, some(0.1), 1.7 + RANDOM.nextDouble() * 0.6, 0, 0, 0.06); break; }
            case SPARKLER: {
                for (int i = 0; i < 2; i++) {
                    hand(emote, true, 0, 0.8f, 9, ParticleTypes.ELECTRIC_SPARK, some(0.35), some(0.35), some(0.35));
                    hand(emote, false, 0, 0.8f, 9, ParticleTypes.ELECTRIC_SPARK, some(0.35), some(0.35), some(0.35));
                }
                if (often(12f)) hand(emote, RANDOM.nextBoolean(), 0, 0.8f, 9, ParticleTypes.FIREWORK, some(0.03), some(0.03), some(0.03));
                break;
            }
            case FIREWORK: {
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
                break;
            }
            case COFFEE: { if (often(3.5f)) hand(emote, true, some3(), 0.4f, 7, ParticleTypes.WHITE_SMOKE, 0, 0, 0.012); break; }
            case AURA: {
                double a = RANDOM.nextDouble() * 2 * Math.PI;
                if (often(16f)) put(ParticleTypes.END_ROD, Math.cos(a) * 0.75, Math.sin(a) * 0.75, 0.1, 0, 0, 0.07 + RANDOM.nextDouble() * 0.05);
                if (often(6f)) put(ParticleTypes.SOUL_FIRE_FLAME, Math.cos(a) * 0.6, Math.sin(a) * 0.6, 0.1, 0, 0, 0.05);
                break;
            }
            case KAZOTSKY: { if (Math.floor(t * 3.4) != Math.floor((t - 0.05) * 3.4)) for (int i = 0; i < 3; i++) put(ParticleTypes.POOF, 0.4, some(0.4), 0.05, 0.05, some(0.05), 0.01); break; }
            case CHEF_KISS: {
                if (at(1.35f)) for (int i = 0; i < 9; i++) hand(emote, true, some3(), 0, 0, i < 3 ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, some(0.1), some(0.1), 0.05);
                break;
            }
            case PROPOSE: {
                if (t > 1.2f && often(5f)) hand(emote, true, 1.6f, 0, 6.5f, ParticleTypes.END_ROD, some(0.03), some(0.03), 0.03);
                if (t > 1.2f && often(1.6f)) around(ParticleTypes.HEART, 1.9);
                break;
            }
            case SNOWBALL: {
                if (during(0.35f, 1.5f) && often(14f)) hand(emote, true, 0.6f, -0.9f, 0.8f, ParticleTypes.SNOWFLAKE, some(0.04), some(0.04), -0.02);
                if (at(2.79f)) for (int i = 0; i < 24; i++) put(ParticleTypes.ITEM_SNOWBALL, 6, 0.05 + some(0.1), 0.25, some(0.12), some(0.12), 0.1);
                break;
            }
            case UMBRELLA: {
                // Rain from the edge of the umbrella, all around.
                float[] top = emote.atHand(t, true, 0, 0.8f, 15);
                for (int i = 0; i < 2; i++) {
                    double a = RANDOM.nextDouble() * 2 * Math.PI, wide = 0.63 + RANDOM.nextDouble() * 0.12;
                    put(ParticleTypes.FALLING_WATER, top[2] + Math.cos(a) * wide, top[0] + Math.sin(a) * wide, top[1] - 0.05, 0, 0, 0);
                }
                if (often(10f)) put(ParticleTypes.SPLASH, top[2] + some(0.5), top[0] + some(0.5), top[1] + 0.25, 0, 0, 0.05);
                break;
            }
            case MIC_DROP: { if (at(1.23f)) for (int i = 0; i < 8; i++) put(ParticleTypes.POOF, 0.62, 0.29, 0.06, some(0.09), some(0.09), 0.02); break; }
            case KARAOKE: case VIOLIN: case GUITAR: case DRUMS: case CONDUCTOR: case HEADBANG: case DISCO: case SHUFFLE: case CONGA: case DANCE: {
                // A note's first speed is its colour.
                if (often(emote == Emote.DANCE ? 2f : 4f)) {
                    Vec3 at = feet.add(ahead.scale(some(0.6))).add(right.scale(some(0.8)));
                    level.addParticle(ParticleTypes.NOTE, at.x, at.y + 1.9 + some(0.3), at.z, RANDOM.nextInt(24) / 24.0, 0, 0);
                }
                break;
            }
            case SNEEZE: { if (during(1.2f, 1.45f)) for (int i = 0; i < 5; i++) put(ParticleTypes.POOF, 0.35, some(0.05), 1.6, 0.16 + RANDOM.nextDouble() * 0.12, some(0.07), some(0.05)); break; }
            case SHIVER: case SNOW_ANGEL: { if (often(12f)) put(ParticleTypes.SNOWFLAKE, some(0.9), some(0.9), emote == Emote.SHIVER ? 2.1 : 0.5, 0, 0, -0.02); break; }
            case SKATE: { if (often(9f)) put(ParticleTypes.SNOWFLAKE, -0.2, some(0.35), 0.06, -0.05, some(0.04), 0.05); break; }
            case MEDITATE: {
                double a = t * 1.8;
                if (often(14f)) put(ParticleTypes.END_ROD, Math.cos(a) * 0.95, Math.sin(a) * 0.95, 0.5 + 0.35 * Math.sin(t), 0, 0, 0.012);
                break;
            }
            case ENERGY: {
                for (int i = 0; i < 2; i++) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.SOUL_FIRE_FLAME, Math.cos(a) * 0.7, Math.sin(a) * 0.7, 0.1, 0, 0, 0.09); }
                if (often(8f)) put(ParticleTypes.ELECTRIC_SPARK, some(0.7), some(0.7), 0.4 + RANDOM.nextDouble() * 1.5, some(0.3), some(0.3), 0.2);
                break;
            }
            case SUPERHERO: { if (at(0.6f)) ring(ParticleTypes.CLOUD, 22, 0, 0.08, 0.35, 0.16, false); break; }
            case BOWLING: { if (at(2.85f)) for (int i = 0; i < 26; i++) put(ParticleTypes.FIREWORK, 1.6, some(0.3), 0.9, some(0.18), some(0.18), some(0.18)); break; }
            case CHEER: { if (at(0.25f) || at(0.75f) || at(1.25f)) for (int i = 0; i < 10; i++) put(ParticleTypes.FIREWORK, some(0.2), some(0.7), 2.2, some(0.1), some(0.1), 0.06 + RANDOM.nextDouble() * 0.1); break; }
            case BALLET: case CATWALK: { if (often(7f)) put(ParticleTypes.CHERRY_LEAVES, some(1), some(1), 2.2 + some(0.3), 0, 0, 0); break; }
            case SAMURAI: { if (t % 1.2f < 0.05f) put(ParticleTypes.SWEEP_ATTACK, 0.9, 0, 1.1, 0, 0, 0); break; }
            case BREAKDANCE: case HELICOPTER: { if (often(9f)) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.POOF, Math.cos(a) * 0.6, Math.sin(a) * 0.6, 0.06, Math.cos(a) * 0.08, Math.sin(a) * 0.08, 0.01); } break; }
            case NINJA: { if (walking && often(14f)) put(ParticleTypes.POOF, -0.35, some(0.2), 0.08, -0.06, some(0.03), 0.02); break; }
            case SKIP: { if (often(6f)) put(ParticleTypes.CHERRY_LEAVES, some(0.8), some(0.8), 2.1 + some(0.3), 0, 0, 0); break; }
            case SWAGGER: { if (often(3f)) put(ParticleTypes.END_ROD, some(0.5), some(0.6), 1.2 + some(0.7), 0, 0, 0.01); break; }
            case STAGGER: { double a = t * 4; if (often(9f)) put(ParticleTypes.CRIT, Math.cos(a) * 0.45, Math.sin(a) * 0.45, 2.1, 0, 0, 0); break; }
            case TREX: {
                if (Math.floor(t * 5.4 / Math.PI) != Math.floor((t - 0.05) * 5.4 / Math.PI)) for (int i = 0; i < 4; i++) put(ParticleTypes.POOF, some(0.3), some(0.3), 0.06, some(0.06), some(0.06), 0.01);
                if (t % 5f > 3.9f && t % 5f < 4.6f) put(ParticleTypes.POOF, 0.6, some(0.08), 1.55, 0.2, some(0.06), some(0.04));
                break;
            }
            case ROCKET: {
                // Two at the feet, two at the hands.
                for (int side = -1; side <= 1; side += 2) {
                    put(ParticleTypes.FLAME, -0.25, side * 0.13, 0.28, -0.02, 0, -0.12);
                    if (often(8f)) put(ParticleTypes.FLAME, -0.1, side * 0.62, 0.95, 0, 0, -0.1);
                    if (often(7f)) put(ParticleTypes.SMOKE, -0.3, side * 0.13, 0.15, -0.03, some(0.02), -0.03);
                }
                break;
            }
            case TOAST: { if (t % 5.2f > 0.7f && t % 5.2f < 1.2f) hand(emote, true, some3(), 0.5f, 9, ParticleTypes.FIREWORK, some(0.05), some(0.05), 0.09); break; }
            case THRONE: { if (often(5f)) put(ParticleTypes.END_ROD, some(0.4), some(0.7), 1 + RANDOM.nextDouble(), 0, 0, 0.02); break; }
            case FISHING: {
                float p = t % 7f;
                if (p > 3.6f && p < 4.9f) for (int i = 0; i < 3; i++) put(ParticleTypes.SPLASH, 1.46 + some(0.15), some(0.15), 0.1, some(0.05), some(0.05), 0.15);
                break;
            }
            case LASER: { if (often(5f)) hand(emote, true, 0, 0, 6 + RANDOM.nextFloat() * 16, ParticleTypes.ELECTRIC_SPARK, some(0.1), some(0.1), some(0.1)); break; }
            case HOMERUN: { if (at(1.36f)) for (int i = 0; i < 14; i++) put(ParticleTypes.CRIT, 0.85, 0.12, 1.02, some(0.3), some(0.3), some(0.3)); break; }
            case BOOMBOX: { if (often(4f)) level.addParticle(ParticleTypes.NOTE, feet.x + some(0.7), feet.y + 2.1 + some(0.2), feet.z + some(0.7), RANDOM.nextInt(24) / 24.0, 0, 0); break; }
            case CARPET: { if (often(9f)) put(ParticleTypes.END_ROD, -0.55, some(0.5), 0.55, -0.03, 0, -0.01); break; }
            case GRILL: { if (often(9f)) put(ParticleTypes.SMOKE, 0.88 + some(0.2), some(0.35), 0.95, 0, 0, 0.05); break; }
            case MAGIC: { if (at(2.3f)) for (int i = 0; i < 24; i++) put(i % 2 == 0 ? ParticleTypes.POOF : ParticleTypes.END_ROD, 0.75, -0.25, 1.35, some(0.12), some(0.12), 0.04 + RANDOM.nextDouble() * 0.12); break; }
            case WEIGHTS: { if (at(4.5f)) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 9; i++) put(ParticleTypes.POOF, 0.62, side * 0.75, 0.06, some(0.12), some(0.12), 0.03); break; }
            case YANDERE: {
                boolean dark = during(2.5f, 5.2f);
                if (!dark && often(7f)) around(ParticleTypes.HEART, 2.0);
                if (dark && often(14f)) put(ParticleTypes.SMOKE, some(0.5), some(0.5), 0.2 + RANDOM.nextDouble() * 1.6, 0, 0, 0.03);
                if (at(2.55f)) ring(ParticleTypes.SMOKE, 18, 0, 0.1, 0.3, 0.12, false);
                break;
            }
            case KUUDERE: {
                if (often(5f)) put(ParticleTypes.SNOWFLAKE, some(0.9), some(0.9), 2 + some(0.4), 0, 0, -0.01);
                if (at(1.15f)) for (int i = 0; i < 5; i++) put(ParticleTypes.END_ROD, 0.4, some(0.15), 1.72, some(0.02), some(0.04), 0.01);
                if (at(4.5f)) for (int i = 0; i < 14; i++) put(ParticleTypes.SNOWFLAKE, 0.1, 0.25, 1.75, some(0.12), 0.05 + some(0.1), 0.03 + some(0.04));
                break;
            }
            case DANDERE: { if (t % 6.5f > 3.6f && t % 6.5f < 5.2f && often(8f)) put(ParticleTypes.POOF, some(0.15), some(0.2), 2.0, 0, some(0.02), 0.04); break; }
            case DEREDERE: { if (often(t > 2.3f ? 12f : 4f)) around(ParticleTypes.HEART, 1.6); break; }
            case LOVE_LETTER: {
                if (at(2.2f)) for (int i = 0; i < 8; i++) hand(emote, true, some3(), 0, 1, i % 2 == 0 ? ParticleTypes.HEART : ParticleTypes.CHERRY_LEAVES, 0.04, some(0.08), 0.05);
                if (t > 2.3f && often(4f)) hand(emote, true, some3(), 0, 1.5f, ParticleTypes.HEART, 0, 0, 0.02);
                break;
            }
            case CHUUNI: {
                if (during(2.1f, 6f)) { double a = RANDOM.nextDouble() * 2 * Math.PI, far = t < 3.7f ? 0.65 : 1.05; put(ParticleTypes.WITCH, Math.cos(a) * far, Math.sin(a) * far, 0.15, 0, 0, 0.08); }
                if (at(3.8f)) { ring(ParticleTypes.POOF, 20, 0, 0.1, 0.4, 0.2, false); for (int i = 0; i < 26; i++) put(ParticleTypes.WITCH, some(0.8), some(0.8), 1 + some(0.9), 0, 0, 0.1); }
                if (during(3.8f, 6f)) hand(emote, true, 0, -8, 0, ParticleTypes.SOUL_FIRE_FLAME, some(0.05), some(0.05), 0.05);
                break;
            }
            case OJOU: { if (t % 6f < 3f && often(5f)) put(ParticleTypes.CHERRY_LEAVES, some(1), some(1), 2.3 + some(0.3), 0, 0, 0); if (often(3f)) put(ParticleTypes.END_ROD, some(0.5), some(0.7), 1.4 + some(0.6), 0, 0, 0.01); break; }
            case MAGICAL: {
                if (during(0.2f, 4.1f)) hand(emote, true, 0, -9.4f, 0, ParticleTypes.END_ROD, some(0.03), some(0.03), some(0.03));
                if (during(1.1f, 4.1f) && often(14f)) put(ParticleTypes.CHERRY_LEAVES, some(0.9), some(0.9), 0.4 + RANDOM.nextDouble() * 2, 0, 0, 0);
                if (at(4.4f)) for (int i = 0; i < 34; i++) { double a = i * Math.PI / 17; put(i % 2 == 0 ? ParticleTypes.FIREWORK : ParticleTypes.TOTEM_OF_UNDYING, -0.5, 0, 1.1, 0, Math.cos(a) * 0.24, Math.sin(a) * 0.24); }
                break;
            }
            case MOE: { if (at(2.65f)) for (int i = 0; i < 14; i++) put(ParticleTypes.HEART, 0.7, some(0.35), 1.2 + some(0.3), 0.15, some(0.1), 0.05); if (during(2.7f, 4.2f) && often(10f)) put(ParticleTypes.HEART, 0.8 + (t - 2.6f) * 1.5, some(0.2), 1.2 + some(0.2), 0, 0, 0.01); break; }
            case SULK: { if (t % 6f > 4.6f && t % 6f < 5.2f) put(ParticleTypes.POOF, 0.55, some(0.05), 0.75, 0.05, some(0.02), -0.01); if (often(5f)) put(ParticleTypes.SPLASH, 0.2 + some(0.3), some(0.3), 1.1, 0, 0, 0.03); break; }
            case IDOL_FAN: { if (often(4f)) level.addParticle(ParticleTypes.NOTE, feet.x + some(0.8), feet.y + 2.3 + some(0.2), feet.z + some(0.8), RANDOM.nextInt(24) / 24.0, 0, 0); break; }
            case SENPAI: { if (t % 5.4f > 1.7f && t % 5.4f < 3.3f && often(9f)) put(ParticleTypes.HEART, 0.1, -0.4 + some(0.3), 2.0 + some(0.2), 0, 0, 0.02); if (often(5f)) put(ParticleTypes.CHERRY_LEAVES, 0.7 + some(0.6), some(0.7), 1.9, 0, 0, 0); break; }
            case MINE: {
                if (during(0.5f, 2.6f) && (t % 0.62f) >= 0.48f && (t % 0.62f) < 0.53f) for (int i = 0; i < 7; i++) put(ParticleTypes.CRIT, 0.68, some(0.25), 0.55 + some(0.1), some(0.25), some(0.25), 0.2);
                if (at(2.55f)) for (int i = 0; i < 16; i++) put(ParticleTypes.POOF, 0.95 + some(0.25), some(0.3), 0.3 + some(0.25), some(0.05), some(0.05), 0.02);
                if (t > 3.3f && often(9f)) put(ParticleTypes.END_ROD, some(0.35), some(0.35), 2.15 + some(0.2), 0, 0, 0.01);
                break;
            }
            case GAMER: {
                float p = t % 7.5f;
                if (p > 4f && p < 6.1f) {
                    if (often(7f)) put(ParticleTypes.ANGRY_VILLAGER, some(0.25), some(0.45), 1.75 + some(0.15), 0, 0, 0);
                    if (often(12f)) put(ParticleTypes.CRIT, 0.73, some(0.25), 0.85, some(0.2), some(0.2), 0.25);
                }
                if (p > 6.2f && p < 7f && often(7f)) put(ParticleTypes.SMOKE, some(0.15), some(0.2), 1.6, 0, 0, 0.03);
                break;
            }
            case CAMPFIRE: {
                if (often(7f)) put(ParticleTypes.SMOKE, 1.23 + some(0.1), some(0.1), 0.65, 0, 0, 0.05);
                if (often(4f)) put(ParticleTypes.FLAME, 1.23 + some(0.15), some(0.15), 0.3, some(0.01), some(0.01), 0.03);
                float p = t % 9f;
                if (p > 5.9f && p < 6.5f) put(ParticleTypes.POOF, 0.35, some(0.04), 1.1, 0.12, some(0.02), 0.01);
                if (p >= 6.55f && p < 6.6f) for (int i = 0; i < 6; i++) hand(emote, true, 0, -10, 0.3f, ParticleTypes.SMOKE, some(0.02), some(0.02), 0.03);
                break;
            }
            case DJ: case PIANO: {
                boolean loud = emote == Emote.DJ ? t % 7f > 3.5f && t % 7f < 6.6f : t % 8f > 4.6f && t % 8f < 7.5f;
                if (often(loud ? 9f : 3f)) {
                    Vec3 at = feet.add(ahead.scale(0.8 + some(0.3))).add(right.scale(some(0.7)));
                    level.addParticle(ParticleTypes.NOTE, at.x, at.y + 1.4 + some(0.3), at.z, RANDOM.nextInt(24) / 24.0, 0, 0);
                }
                if (emote == Emote.DJ && t % 7f >= 3.5f && t % 7f < 3.55f) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 14; i++) put(ParticleTypes.FIREWORK, 0.8, side * 0.75, 0.9, some(0.04), some(0.06), 0.15 + RANDOM.nextDouble() * 0.2);
                break;
            }
            case RAMEN: { if (t % 8f < 5.7f && often(5f)) hand(emote, false, some3(), 0.6f, 6, ParticleTypes.WHITE_SMOKE, 0, 0, 0.015); break; }
            case BUBBLE_TEA: { if (t % 5.6f > 3.6f && t % 5.6f < 5.1f && often(8f)) around(ParticleTypes.HEART, 1.95); break; }
            case BALLOONS: {
                if (at(3.3f)) for (int i = 0; i < 12; i++) hand(emote, true, -5, -11, 1, i % 2 == 0 ? ParticleTypes.POOF : ParticleTypes.CRIT, some(0.12), some(0.12), some(0.12));
                if (at(3.9f)) for (int i = 0; i < 12; i++) hand(emote, true, 5, -11, -1, i % 2 == 0 ? ParticleTypes.POOF : ParticleTypes.CRIT, some(0.12), some(0.12), some(0.12));
                if (at(4.3f)) for (int i = 0; i < 12; i++) hand(emote, true, 0, -15, 0, i % 2 == 0 ? ParticleTypes.POOF : ParticleTypes.CRIT, some(0.12), some(0.12), some(0.12));
                if (at(4.75f)) ring(ParticleTypes.POOF, 14, 0, 0.08, 0.3, 0.1, false);
                if (during(4.8f, 5.8f)) put(ParticleTypes.CRIT, Math.cos(t * 6) * 0.4, Math.sin(t * 6) * 0.4, 1.35, 0, 0, 0);
                break;
            }
            case TNT: {
                if (during(1.5f, 3f) && often(12f)) hand(emote, true, 3.6f, 0, 7, ParticleTypes.SMOKE, 0, 0, 0.02);
                if (at(3f)) {
                    ring(ParticleTypes.POOF, 24, 0.4, 0.9, 0.3, 0.25, false);
                    for (int i = 0; i < 40; i++) put(i % 3 == 0 ? ParticleTypes.FLAME : i % 3 == 1 ? ParticleTypes.POOF : ParticleTypes.SMOKE, 0.5 + some(0.3), some(0.4), 1 + some(0.4), some(0.18), some(0.18), some(0.15));
                }
                if (during(3.1f, 5.3f) && often(9f)) put(ParticleTypes.SMOKE, some(0.25), some(0.3), 2, 0, 0, 0.04);
                if (at(4.4f) || at(4.85f)) for (int i = 0; i < 5; i++) put(ParticleTypes.SMOKE, 0.4, some(0.05), 1.6, 0.1, some(0.03), 0.01);
                break;
            }
            case FROZEN: {
                if (t < 2f && often(14f) || t >= 2f && t < 4.5f && often(4f)) put(ParticleTypes.SNOWFLAKE, some(0.9), some(0.9), 2.1, 0, 0, -0.02);
                if (at(4.5f)) for (int i = 0; i < 34; i++) put(i % 2 == 0 ? ParticleTypes.ITEM_SNOWBALL : ParticleTypes.SNOWFLAKE, some(0.5), some(0.5), 0.3 + RANDOM.nextDouble(), some(0.2), some(0.2), 0.12);
                break;
            }
            case GRAVE: {
                if (at(1.55f)) ring(ParticleTypes.POOF, 14, -0.6, 0.08, 0.35, 0.07, false);
                if (at(1.95f)) for (int i = 0; i < 12; i++) put(ParticleTypes.POOF, -1.7 + some(0.15), some(0.45), 0.08, some(0.04), some(0.04), 0.03);
                break;
            }
            case PANDA: {
                float p = t % 8f;
                if (p < 5f && often(6f)) put(ParticleTypes.HAPPY_VILLAGER, 0.3, some(0.12), 0.85 + some(0.1), 0, 0, 0);
                if (p > 5.4f && p < 7f && often(6f)) around(ParticleTypes.HEART, 1.2);
                break;
            }
            case MONEY: { if (often(5f)) put(ParticleTypes.HAPPY_VILLAGER, 0.9 + some(0.5), some(0.7), 1.2 + some(0.6), 0, 0, 0); break; }
            case DETECTIVE: {
                float p = t % 7f;
                if (p >= 4.95f && p < 5f) for (int i = 0; i < 9; i++) put(ParticleTypes.END_ROD, 0.1, -0.35 + some(0.1), 2.3, some(0.05), some(0.05), 0.03 + some(0.03));
                if (p < 4.9f && often(3f)) hand(emote, true, 0, 0, 6, ParticleTypes.END_ROD, 0, 0, 0.005);
                break;
            }
            case TOTEM: {
                if (at(0.05f)) for (int i = 0; i < 10; i++) put(ParticleTypes.CRIT, 0.25, some(0.25), 1.2 + some(0.3), some(0.25), some(0.25), 0.1);
                if (during(1.2f, 2.4f)) for (int i = 0; i < 6; i++) put(ParticleTypes.TOTEM_OF_UNDYING, some(0.2), some(0.2), 1.1 + some(0.4), some(0.35), some(0.35), 0.15 + RANDOM.nextDouble() * 0.35);
                break;
            }
            case BONES: {
                if (during(0.9f, 4.3f) && often(7f)) put(ParticleTypes.POOF, some(0.9), some(0.9), 0.1, 0, 0, 0.01);
                if (at(4.9f)) for (int i = 0; i < 5; i++) around(ParticleTypes.HEART, 1.95);
                break;
            }
            case CRYSTAL: {
                if (during(0.4f, 2.5f) && often(8f)) put(ParticleTypes.PORTAL, 0.65 + some(0.3), some(0.35), 1 + some(0.3), 0, 0, 0);
                if (at(3.45f)) ring(ParticleTypes.END_ROD, 24, 0, 2.5, 0.3, 0.16, false);
                if (during(3.4f, 5f) && often(16f)) put(ParticleTypes.END_ROD, some(0.5), some(0.5), 2.5 + some(0.4), some(0.05), some(0.05), some(0.04));
                break;
            }
            case HIMEDERE: {
                if (during(0.9f, 2.7f) && often(5f)) put(ParticleTypes.END_ROD, 0.2, some(0.7), 1.9 + some(0.4), 0, 0, 0.01);
                if (at(3.25f) || at(3.8f) || at(4.25f)) put(ParticleTypes.CRIT, 0.6, -0.3, 0.9, 0.1, 0, -0.1);
                break;
            }
            case MAID: {
                if (at(0.9f)) for (int i = 0; i < 8; i++) put(ParticleTypes.CHERRY_LEAVES, some(0.8), some(0.8), 1.9 + some(0.3), 0, 0, 0);
                if (during(3.4f, 5f) && often(4f)) put(ParticleTypes.HEART, 0.8 + some(0.2), -0.3 + some(0.3), 1.7, 0, 0, 0.01);
                break;
            }
            case BATH: {
                if (often(5f)) put(ParticleTypes.POOF, 0.3 + some(0.6), some(0.4), 0.75, 0, 0, 0.015);
                if (often(2f)) put(ParticleTypes.SPLASH, 0.5 + some(0.4), some(0.35), 0.7, 0, 0, 0);
                break;
            }
            case BOX: { if (at(0.1f)) ring(ParticleTypes.POOF, 14, 0.2, 0.1, 0.6, 0.05, false); break; }
            case TROMBONE: { if (at(0.55f) || at(1.05f) || at(1.5f) || t > 2f && t < 3.5f && often(5f)) put(ParticleTypes.NOTE, 1.1, -0.2, 1.7, 0, 0, 0); break; }
            case AIRHORN: { float b = t % 3.4f; if (b > 0.5f && b < 2.2f && often(9f)) put(ParticleTypes.NOTE, 0.5 + some(0.3), 0.3 + some(0.4), 2.5 + some(0.2), 0, 0, 0); break; }
            case FART: {
                if (during(1.45f, 2.3f)) for (int i = 0; i < 2; i++) put(ParticleTypes.POOF, -0.35, 0.15 + some(0.1), 0.75, -0.12 - RANDOM.nextDouble() * 0.08, some(0.05), 0.01);
                if (during(1.5f, 3.4f) && often(6f)) put(ParticleTypes.CAMPFIRE_COSY_SMOKE, -0.7 + some(0.3), some(0.4), 0.8, -0.01, some(0.006), 0.02);
                break;
            }
            case BURP: { if (during(2.2f, 2.9f)) for (int i = 0; i < 2; i++) put(ParticleTypes.POOF, 0.4, some(0.05), 1.6, 0.16, some(0.04), 0.01 + some(0.02)); break; }
            case CREEPER: {
                if (during(1.6f, 3.2f) && often(10f)) around(ParticleTypes.SMOKE, 1.9);
                if (at(3.2f)) { ring(ParticleTypes.POOF, 24, 0, 0.9, 0.3, 0.24, false); for (int i = 0; i < 24; i++) put(i % 2 == 0 ? ParticleTypes.POOF : ParticleTypes.SMOKE, some(0.5), some(0.5), 1 + some(0.8), some(0.16), some(0.16), some(0.14)); }
                break;
            }
            case RIMSHOT: { if (at(1.15f)) for (int i = 0; i < 8; i++) put(ParticleTypes.CRIT, 0.55 + some(0.2), -0.8 + some(0.2), 1.25, some(0.1), some(0.1), 0.1); break; }
            case JUMPSCARE: { if (during(1.9f, 3.2f)) put(ParticleTypes.SMOKE, some(0.35), some(0.35), 1.9 + some(0.3), 0, 0, 0.05); break; }
            case GRASS: { if (during(2.1f, 5.8f) && often(6f)) put(ParticleTypes.HAPPY_VILLAGER, 0.85 + some(0.35), 0.2 + some(0.35), 0.6, 0, 0, 0); break; }
            case CLOWN: { float b = t % 4f; if (b > 1.9f && often(4f)) around(ParticleTypes.NOTE, 2.2); break; }
            case BRAIN: { if (during(3.5f, 5.9f) && often(18f)) put(ParticleTypes.END_ROD, some(0.5), some(0.5), 2.7 + some(0.4), some(0.06), some(0.06), some(0.06)); break; }
            case STONKS: { if (at(3.4f)) for (int i = 0; i < 12; i++) put(ParticleTypes.HAPPY_VILLAGER, -0.5, -0.9 + some(0.3), 2 + some(0.3), 0, 0, 0); break; }
            case BANANA: { if (at(2.05f)) ring(ParticleTypes.POOF, 14, -0.6, 0.1, 0.4, 0.08, false); break; }
            case TOILET: { float b = t % 9f; if (b > 7.1f && b < 8.2f && often(14f)) put(ParticleTypes.SPLASH, some(0.25), some(0.25), 0.55, 0, 0, 0.05); break; }
            case MEWING: { if (at(3.45f)) for (int i = 0; i < 8; i++) put(ParticleTypes.END_ROD, 0.3, 0.3, 1.55, some(0.05), some(0.05), some(0.05)); break; }
            case CAT_VIBE: { if (often(2f)) put(ParticleTypes.NOTE, some(0.3), some(0.7), 2.1 + some(0.2), 0, 0, 0); break; }
            case BONK: { if (at(1.25f)) for (int i = 0; i < 16; i++) put(ParticleTypes.CRIT, 0.9, 0.2, 1, some(0.35), some(0.35), 0.15 + some(0.2)); break; }
            case TABLE_FLIP: { if (during(0.6f, 2.2f) && often(7f)) put(ParticleTypes.ANGRY_VILLAGER, some(0.25), some(0.45), 1.95 + some(0.15), 0, 0, 0); break; }
            case ASCEND: {
                if (often(14f)) put(ParticleTypes.END_ROD, some(0.8), some(0.8), 0.2, 0, 0, 0.06);
                break;
            }
            case POTATO: { if (during(1.5f, 4.2f) && often(10f)) put(ParticleTypes.TOTEM_OF_UNDYING, 0.2 + some(0.3), some(0.3), 2.4, some(0.1), some(0.1), 0.1); if (t > 4.7f && often(4f)) around(ParticleTypes.HEART, 1.9); break; }
            case SPEEN: { float b = t % 9f; if (b > 2.5f && b < 7f && often(20f)) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.POOF, Math.cos(a) * 0.6, Math.sin(a) * 0.6, 0.1, Math.cos(a) * 0.1, Math.sin(a) * 0.1, 0.01); } break; }
            case RAINCLOUD: { if (often(14f)) put(ParticleTypes.SPLASH, some(0.5), some(0.5), 0.05, 0, 0, 0); if (t % 7f > 4.6f && t % 7f < 4.9f) around(ParticleTypes.ELECTRIC_SPARK, 1.8); break; }
            case COPIUM: { float b = t % 3f; if (b > 1.45f && b < 2.4f && often(12f)) put(ParticleTypes.WHITE_SMOKE, 0.45, some(0.1), 1.6, 0.05, some(0.03), 0.01); break; }
            case CART: { if (walking && often(10f)) put(ParticleTypes.ELECTRIC_SPARK, some(0.5), RANDOM.nextBoolean() ? 0.35 : -0.35, 0.05, -0.1, some(0.05), 0.05); break; }
            case CACTUS: { if (at(2f)) for (int i = 0; i < 14; i++) put(ParticleTypes.CRIT, 0.4, some(0.3), 1.2 + some(0.2), some(0.2), some(0.2), 0.12); if (during(2f, 3.5f) && often(5f)) put(ParticleTypes.ANGRY_VILLAGER, some(0.2), some(0.4), 2, 0, 0, 0); break; }
            case MICROWAVE: { float b = t % 9f; if (b > 4f && b < 8.4f && often(8f)) put(ParticleTypes.WHITE_SMOKE, some(0.4), some(0.5), 1.6 + some(0.4), 0, 0, 0.03); break; }
            case ALARM: { float b = t % 7f; if (b >= 4.17f && b < 4.22f) for (int i = 0; i < 10; i++) put(ParticleTypes.CRIT, -0.5, 0.95, 0.3, some(0.2), some(0.2), 0.15); break; }
            case GG: { if (at(0.4f) || at(2f) || at(3.6f)) for (int i = 0; i < 14; i++) put(ParticleTypes.FIREWORK, some(0.2), some(0.6), 2.7, some(0.1), some(0.15), 0.1 + some(0.1)); break; }
            case UFO: { if (during(1.6f, 6f) && often(16f)) put(ParticleTypes.END_ROD, some(0.5), some(0.5), 0.1, 0, 0, 0.12); if (at(6.4f)) ring(ParticleTypes.POOF, 14, 0, 0.1, 0.4, 0.08, false); break; }
            case CANNON: { if (during(0.9f, 2.6f) && often(12f)) put(ParticleTypes.SMOKE, 0.9, some(0.08), 0.35, 0, 0, 0.04); if (at(2.6f)) { ring(ParticleTypes.POOF, 20, 0, 1.4, 0.4, 0.12, false); for (int i = 0; i < 14; i++) put(ParticleTypes.FLAME, some(0.2), some(0.2), 1.5, some(0.08), some(0.08), 0.2 + some(0.1)); } if (at(4.3f)) ring(ParticleTypes.POOF, 14, 0, 0.1, 0.4, 0.08, false); break; }
            case TRAIN: { if (often(6f)) put(ParticleTypes.CAMPFIRE_COSY_SMOKE, 1, some(0.08), 1.75, -0.02, some(0.01), 0.05); break; }
            case JETPACK: { if (often(22f)) put(ParticleTypes.FLAME, -0.3, RANDOM.nextBoolean() ? 0.17 : -0.17, 0.75, some(0.02), some(0.02), -0.14); if (often(10f)) put(ParticleTypes.SMOKE, -0.3, some(0.25), 0.3, some(0.03), some(0.03), -0.04); break; }
            case LOOTBOX: { if (at(2.85f)) for (int i = 0; i < 24; i++) put(ParticleTypes.TOTEM_OF_UNDYING, 0.9, some(0.3), 0.7, some(0.2), some(0.25), 0.3 + some(0.2)); if (during(3f, 6.3f) && often(8f)) put(ParticleTypes.END_ROD, 0.9 + some(0.3), some(0.4), 0.8, 0, 0, 0.06); break; }
            case PEARL: {
                // Gone here, there over there; 22 skin pixels to the player's left.
                if (at(1.35f) || at(3.85f)) for (int i = 0; i < 24; i++) { put(ParticleTypes.PORTAL, some(0.3), some(0.3), 1 + some(0.8), some(0.5), some(0.5), some(0.5)); put(ParticleTypes.PORTAL, some(0.3), -1.3 + some(0.3), 1 + some(0.8), some(0.5), some(0.5), some(0.5)); }
                break;
            }
            case ANGEL: { float b = t % 8f; if (b > 0.5f && b < 2.5f && often(5f)) put(ParticleTypes.FLAME, 0, 0.75 + some(0.15), 1.5, 0, 0, 0.02); if (b > 2.9f && b < 4.9f && often(5f)) put(ParticleTypes.END_ROD, some(0.1), -0.75 + some(0.15), 1.9, 0, 0, 0.02); break; }
            case VENDING: { if (at(3.5f) || at(4.2f)) for (int i = 0; i < 10; i++) put(ParticleTypes.CRIT, 0.4, 0.95, 0.8, some(0.25), some(0.25), 0.12); if (during(7.1f, 8.3f) && often(4f)) put(ParticleTypes.HAPPY_VILLAGER, some(0.4), some(0.4), 2, 0, 0, 0); break; }
            case TREASURE: { if (at(2.5f)) for (int i = 0; i < 26; i++) put(ParticleTypes.TOTEM_OF_UNDYING, 1, some(0.35), 0.7, some(0.2), some(0.25), 0.32 + some(0.2)); if (during(2.7f, 7.4f) && often(9f)) put(ParticleTypes.END_ROD, 1 + some(0.3), some(0.45), 0.8, 0, 0, 0.05); break; }
            case SNOWMAN: { if (during(0.2f, 2f) && often(16f)) put(ParticleTypes.ITEM_SNOWBALL, 0.2, -0.8 + some(0.3), 0.1, some(0.05), some(0.05), 0.06); if (at(3f) || at(4.1f) || at(8.6f)) for (int i = 0; i < 14; i++) put(ParticleTypes.ITEM_SNOWBALL, 0.1 + some(0.3), -0.95 + some(0.3), 1.1, 0, 0, 0.1); if (often(6f)) put(ParticleTypes.SNOWFLAKE, some(1.6), some(1.6), 2.6, 0, 0, -0.02); break; }
            case REVERSE: { if (at(0.35f)) for (int i = 0; i < 12; i++) put(ParticleTypes.CRIT, 0.3, some(0.2), 1.2, some(0.25), some(0.25), 0.1); if (at(1.7f)) for (int i = 0; i < 18; i++) put(ParticleTypes.END_ROD, 0.9, some(0.5), 1.1 + some(0.6), 0.03, some(0.1), some(0.1)); if (at(2.5f)) for (int i = 0; i < 10; i++) put(ParticleTypes.FIREWORK, 1.1, some(0.2), 1.1, 0.3, some(0.1), some(0.1)); break; }
            case BLACK_HOLE: {
                if (during(1.3f, 5.9f) && often(22f)) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.PORTAL, Math.cos(a) * 0.3, Math.sin(a) * 0.3, 2.6, Math.cos(a) * 1.6, Math.sin(a) * 1.6, -1.2); }
                if (at(6.05f)) { for (int i = 0; i < 24; i++) put(ParticleTypes.END_ROD, 0, 0, 3.1, some(0.35), some(0.35), some(0.2)); ring(ParticleTypes.POOF, 16, 0, 0.1, 0.4, 0.1, false); }
                break;
            }
            case SHARK: { float b = t % 8f; if (b < 5f && often(8f)) { double a = b * Math.PI / 2.2; put(ParticleTypes.SPLASH, Math.cos(a) * 1.25, -Math.sin(a) * 1.25, 0.15, 0, 0, 0.1); } if (at(5.35f)) for (int i = 0; i < 24; i++) put(ParticleTypes.SPLASH, some(0.4), -1.5 + some(0.4), 0.2, some(0.2), some(0.2), 0.3); break; }
            case TORNADO: { float b = t % 7f; if (b > 0.8f && b < 5.8f && often(24f)) { double a = RANDOM.nextDouble() * 2 * Math.PI; put(ParticleTypes.POOF, Math.cos(a) * 0.8, Math.sin(a) * 0.8, 0.1, -Math.sin(a) * 0.15, Math.cos(a) * 0.15, 0.12); } break; }
            case PHOENIX: {
                if (during(0.3f, 2f) && often(24f)) put(ParticleTypes.FLAME, some(0.4), some(0.4), 0.2 + some(0.2), 0, 0, 0.08);
                if (during(1.7f, 3.2f) && often(7f)) put(ParticleTypes.SMOKE, some(0.3), some(0.3), 0.3, 0, 0, 0.04);
                if (at(3.2f)) { ring(ParticleTypes.FLAME, 30, 0, 0.3, 0.3, 0.2, false); for (int i = 0; i < 16; i++) put(ParticleTypes.FLAME, some(0.3), some(0.3), 1, some(0.1), some(0.1), 0.25 + some(0.1)); }
                if (during(3.4f, 6.8f) && often(14f)) put(ParticleTypes.FLAME, -0.3, some(1.5), 1.8 + some(0.5), -0.03, 0, -0.02);
                break;
            }
            default: break;
        }
    }
}
