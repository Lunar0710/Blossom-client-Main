package dev.crystal.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * How each pet gets around on the ground, and the trick it does now and then
 * while you stand still. Only the clock and your pace go in, so every player
 * sees the same. The same formulas as petMotion.ts in the launcher.
 *
 * Also compiled into the 1.8.9 client (client-1.8.9/build.gradle), so only syntax of Java 8 here.
 */
final class PetMotion {
    enum Gait { TROT, HOP, LEAP, WADDLE, SLIDE, CRAWL, TUMBLE, WOBBLE, FLIT, GLIDE, MARCH, FIN, PULSE, BIN, GALLOP, BLOB, SLED, BALL }
    enum Trick { NONE, PECK, SPIN, LEAP, CHASE, ROLL, BUCK, BOUNCE, SOMERSAULT, TWIST, FLOP, BOO, DANCE, BREACH, RATTLE, FLAP, ROAR, PUDDLE, MELT, SNIFF }

    /** Where a pet likes to be (on the head, on the shoulder or beside you), its size there, how far its feet are below its centre, and how it moves. */
    static final class Place {
        final boolean shoulder, head;
        final float size, feet;
        final Gait gait;
        final Trick trick;

        Place(boolean shoulder, float size, float feet, Gait gait, Trick trick) {
            this(shoulder, false, size, feet, gait, trick);
        }

        /** A pet for the head also counts as one for the shoulder: there it goes when a hat is in the way. */
        Place(boolean shoulder, boolean head, float size, float feet, Gait gait, Trick trick) {
            this.shoulder = shoulder;
            this.head = head;
            this.size = size;
            this.feet = feet;
            this.gait = gait;
            this.trick = trick;
        }
    }

    private static final Place ANY = new Place(false, 1f, 4.8f, Gait.TROT, Trick.NONE);
    // The same table as PET_PLACE in the launcher's cosmeticShapes.ts.
    private static final Map<String, Place> PLACES = new HashMap<String, Place>();
    static {
        PLACES.put("pet_chick", new Place(false, 1f, 4.8f, Gait.WADDLE, Trick.PECK));
        PLACES.put("pet_turtle", new Place(true, true, 1.25f, 2.6f, Gait.CRAWL, Trick.SPIN));
        PLACES.put("pet_frog", new Place(false, 1f, 5f, Gait.LEAP, Trick.LEAP));
        PLACES.put("pet_cat", new Place(true, 0.8f, 4.5f, Gait.TROT, Trick.NONE));
        PLACES.put("pet_fox", new Place(true, 0.8f, 4.5f, Gait.TROT, Trick.NONE));
        PLACES.put("pet_red_panda", new Place(true, 0.8f, 4.5f, Gait.TROT, Trick.NONE));
        PLACES.put("pet_owl", new Place(true, 0.8f, 4.6f, Gait.HOP, Trick.NONE));
        PLACES.put("pet_wolf", new Place(false, 1.25f, 4.8f, Gait.TROT, Trick.CHASE));
        PLACES.put("pet_pig", new Place(false, 1.25f, 4.8f, Gait.TROT, Trick.ROLL));
        PLACES.put("pet_cow", new Place(false, 1.25f, 4.9f, Gait.TROT, Trick.BUCK));
        PLACES.put("pet_sheep", new Place(false, 1.25f, 4.9f, Gait.HOP, Trick.BOUNCE));
        PLACES.put("pet_panda", new Place(false, 1.25f, 4.7f, Gait.TUMBLE, Trick.SOMERSAULT));
        PLACES.put("pet_bunny", new Place(false, 1f, 4.7f, Gait.HOP, Trick.TWIST));
        PLACES.put("pet_fat_cat", new Place(false, 1.5f, 4.8f, Gait.WOBBLE, Trick.FLOP));
        PLACES.put("pet_capybara", new Place(false, 1.25f, 5f, Gait.TROT, Trick.NONE));
        PLACES.put("pet_bee", new Place(false, 1f, 2.9f, Gait.FLIT, Trick.TWIST));
        PLACES.put("pet_ghost", new Place(false, 1.15f, 4.2f, Gait.GLIDE, Trick.BOO));
        PLACES.put("pet_axolotl", new Place(false, 1.3f, 2.4f, Gait.CRAWL, Trick.BOUNCE));
        PLACES.put("pet_robot", new Place(false, 1f, 6.5f, Gait.MARCH, Trick.DANCE));
        PLACES.put("pet_shark", new Place(false, 1f, 0.6f, Gait.FIN, Trick.BREACH));
        PLACES.put("pet_octopus", new Place(false, 1f, 6f, Gait.PULSE, Trick.BOUNCE));
        PLACES.put("pet_tonni", new Place(false, 1f, 5.5f, Gait.BIN, Trick.RATTLE));
        PLACES.put("pet_penguin", new Place(false, 1.2f, 5f, Gait.SLIDE, Trick.FLAP));
        PLACES.put("pet_dragon", new Place(false, 1.25f, 5f, Gait.GALLOP, Trick.ROAR));
        PLACES.put("pet_slime", new Place(false, 1.1f, 4.5f, Gait.BLOB, Trick.PUDDLE));
        PLACES.put("pet_snowman", new Place(false, 1.2f, 5f, Gait.SLED, Trick.MELT));
        PLACES.put("pet_hedgehog", new Place(false, 1.1f, 4.8f, Gait.BALL, Trick.SNIFF));
        PLACES.put("pet_allay", new Place(false, 1.1f, 2.2f, Gait.GLIDE, Trick.TWIST));
        PLACES.put("pet_creeper", new Place(false, 1.2f, 4.8f, Gait.WADDLE, Trick.PUDDLE));
    }

    static Place place(String model) {
        Place place = PLACES.get(model);
        return place == null ? ANY : place;
    }

    private static final float PI = (float) Math.PI;

    private PetMotion() {}

    /** 0 while waiting, then from 0 to 1 for {@code length} out of every {@code every} seconds. */
    private static float part(float t, float every, float length) {
        float at = t % every - (every - length);
        return at <= 0f ? 0f : at / length;
    }

    private static float smooth(float from, float to, float v) {
        float p = Mth.clamp((v - from) / (to - from), 0f, 1f);
        return p * p * (3f - 2f * p);
    }

    private static float ease(float p) { return smooth(0f, 1f, p); }
    private static float sin(float v) { return Mth.sin(v); }
    private static float cos(float v) { return Mth.cos(v); }
    private static float abs(float v) { return Math.abs(v); }
    private static float max(float a, float b) { return Math.max(a, b); }
    private static float floor(float v) { return Mth.floor(v); }

    /** From the ground under the pet (pixels, model space) to its centre, moved and sized. */
    static void apply(PoseStack matrices, Gait gait, Trick trick, float age, float move, float size, float feet) {
        float t = age / 20f, m = Mth.clamp(move, 0f, 1f), i = 1f - m;
        float x = 0f, y = 0f, z = 0f, yaw = sin(0.6f * t) * 16f * i, lean = 0f, roll = 0f, tumble = 0f, side = 0f, sq = 1f;
        float p, q, slide, walk;
        switch (gait) {
            case TROT: { y = abs(sin(9f*t)) * 0.7f * m; lean = sin(9f*t) * 4f * m; z = -2f * m; break; }
            case HOP: { y = abs(sin(7f*t)) * 3f * m; lean = -cos(14f*t) * 7f * m; z = -2f * m; break; }
            case LEAP: { y = max(0f, sin(6f*t)) * 5f * m; lean = -cos(6f*t) * 16f * m; sq = 1f - max(0f, -sin(6f*t)) * 0.2f * m; z = -2f * m; break; }
            case WADDLE: { roll = sin(10f*t) * 9f * m; yaw += cos(10f*t) * 7f * m; z = -2f * m; break; }
            case SLIDE: { slide = smooth(0.9f, 1f, m); walk = m * (1f - slide); roll = sin(8f*t) * 13f * walk; yaw += cos(8f*t) * 10f * walk; tumble = 78f * slide; y = slide * (-3f + sin(11f*t) * 0.3f); yaw += sin(3f*t) * 8f * slide; z = -2f * m; break; }
            case CRAWL: { yaw += sin(6f*t) * 11f * m; roll = cos(6f*t) * 4f * m; z = -2f * m; break; }
            case TUMBLE: { y = abs(sin(5f*t)) * 1.2f * m; lean = sin(5f*t) * 9f * m; roll = cos(5f*t) * 6f * m; z = -2f * m; break; }
            case WOBBLE: { sq = 1f + sin(12f*t) * 0.07f * m; roll = sin(6f*t) * 6f * m; z = -3f * m; break; }
            case FLIT: { p = part(t, 3f, 0.9f); y = sin(p * PI) * 3f * i + (1.2f + abs(sin(5f*t)) * 2f) * m; x = sin(p * PI) * -2f * i; roll = sin(9f*t) * 6f * m; break; }
            case GLIDE: { y = 0.5f + sin(2f*t) * 0.5f; x = sin(1.3f*t) * 1.5f; lean = 14f * m; z = -3f * m; break; }
            case MARCH: { y = abs(sin(8f*t)) * 0.6f * m; roll = (sin(8f*t) > 0f ? 3f : -3f) * m; yaw = floor(sin(0.9f*t) * 2.5f) * 12f * i; break; }
            case FIN: { x = sin(1.1f*t) * 5f * i; z = cos(1.1f*t) * 7f * i - 2f * m; yaw = (t * 1.1f * 57.29578f + 90f) % 360f * i + sin(5f*t) * 9f * m; roll = sin(5f*t) * 7f * m; break; }
            case PULSE: { sq = 1f + sin(4f*t) * 0.06f * i + sin(9f*t) * 0.16f * m; y = max(0f, sin(9f*t)) * 2.4f * m; z = -2f * m; break; }
            case BIN: { y = abs(sin(7f*t)) * 1.8f * m; roll = sin(7f*t) * 9f * m; z = -2f * m; break; }
            case GALLOP: { y = max(0f, sin(10f*t)) * 1.7f * m; lean = -cos(10f*t) * 9f * m; z = -2f * m; break; }
            case BLOB: { q = sin(7f*t); y = max(0f, q) * 4.5f * m; sq = 1f + (q > 0f ? q * 0.2f : q * 0.34f) * m + sin(3f*t) * 0.05f * i; z = -2f * m; break; }
            case SLED: { y = abs(sin(13f*t)) * 0.25f * m; lean = -7f * m; roll = sin(3f*t) * 8f * m; yaw += cos(3f*t) * 12f * m; z = -3f * m; break; }
            case BALL: { q = smooth(0.35f, 0.8f, m); tumble = t * 460f % 360f * q; y = abs(sin(8f*t)) * 0.8f * q; z = -2f * m; break; }
            default: break;
        }
        switch (trick) {
            case PECK: { p = part(t, 5f, 1.5f); lean += abs(sin(p * PI * 3f)) * 32f * i; break; }
            case SPIN: { p = part(t, 10f, 2f); yaw += ease(p) * 720f * i; sq *= 1f - sin(p * PI) * 0.15f * i; break; }
            case LEAP: { p = part(t, 6f, 0.9f); y += sin(p * PI) * 7f * i; lean += -cos(p * PI) * 18f * (p > 0f ? 1f : 0f) * i; break; }
            case CHASE: { p = part(t, 9f, 2.2f); yaw += ease(p) * 1080f * i; roll += sin(p * PI) * 12f * i; break; }
            case ROLL: { p = part(t, 11f, 2f); side += ease(p) * 360f * i; y += sin(p * PI) * 1.2f * i; break; }
            case BUCK: { p = part(t, 8f, 1.1f); lean += sin(p * PI * 2f) * 20f * i; y += abs(sin(p * PI * 2f)) * 2.2f * i; break; }
            case BOUNCE: { p = part(t, 7f, 1.8f); y += abs(sin(p * PI * 3f)) * 4f * i; break; }
            case SOMERSAULT: { p = part(t, 8f, 1.4f); tumble += ease(p) * 360f * i; y += sin(p * PI) * 3f * i; break; }
            case TWIST: { p = part(t, 6f, 0.9f); yaw += ease(p) * 360f * i; y += sin(p * PI) * 6f * i; break; }
            case FLOP: { p = part(t, 14f, 6f); q = smooth(0f, 0.08f, p) * (1f - smooth(0.88f, 1f, p)); side += q * 90f * i; y -= q * 1.6f * i; break; }
            case BOO: { p = part(t, 9f, 2.4f); q = sin(p * PI); y -= q * q * 9f * i; yaw += ease(p) * 360f * i; break; }
            case DANCE: { p = part(t, 8f, 2.4f); q = p > 0f ? 1f : 0f; roll += (sin(p * PI * 8f) > 0f ? 12f : -12f) * q * i; y += abs(sin(p * PI * 8f)) * 1.5f * i; break; }
            case BREACH: { p = part(t, 9f, 1.3f); y += sin(p * PI) * 12f * i; lean += -cos(p * PI) * 48f * (p > 0f ? 1f : 0f) * i; break; }
            case RATTLE: { p = part(t, 8f, 1.3f); roll += sin(p * PI * 10f) * sin(p * PI) * 13f * i; y += abs(sin(p * PI * 5f)) * 1.2f * i; break; }
            case FLAP: { p = part(t, 7f, 1.6f); y += abs(sin(p * PI * 3f)) * 3.4f * i; roll += sin(p * PI * 6f) * 6f * i; break; }
            case ROAR: { p = part(t, 7f, 2f); q = smooth(0f, 0.2f, p) * (1f - smooth(0.8f, 1f, p)); lean -= q * 17f * i; yaw += sin(p * PI * 4f) * 10f * q * i; break; }
            case PUDDLE: { p = part(t, 8f, 2.4f); q = smooth(0f, 0.25f, p) * (1f - smooth(0.7f, 0.8f, p)); sq *= 1f - q * 0.6f * i; y += sin(smooth(0.72f, 1f, p) * PI) * 6f * i; break; }
            case MELT: { p = part(t, 10f, 3.5f); q = smooth(0f, 0.4f, p) * (1f - smooth(0.75f, 1f, p)); sq *= 1f - q * 0.42f * i; roll += sin(p * PI * 6f) * 5f * q * i; break; }
            case SNIFF: { p = part(t, 6f, 2.6f); q = smooth(0f, 0.15f, p) * (1f - smooth(0.85f, 1f, p)); lean += (12f + sin(p * PI * 14f) * 5f) * q * i; yaw += sin(p * PI * 2f) * 42f * q * i; break; }
            default: break;
        }
        float deg = PI / 180f;
        // x and z are the launcher's; here y points down and z back.
        matrices.translate(x, -y, -z);
        matrices.mulPose(Axis.YP.rotation(-yaw * deg));
        if (roll != 0f) matrices.mulPose(Axis.ZP.rotation(-roll * deg));
        if (lean != 0f) matrices.mulPose(Axis.XP.rotation(lean * deg));
        matrices.scale(size * (2f - sq), size * sq, size * (2f - sq));
        matrices.translate(0f, -feet, 0f);
        if (tumble != 0f) matrices.mulPose(Axis.XP.rotation(tumble * deg));
        if (side != 0f) matrices.mulPose(Axis.ZP.rotation(-side * deg));
    }
}
