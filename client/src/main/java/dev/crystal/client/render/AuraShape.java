package dev.crystal.client.render;

import dev.crystal.client.util.CosmeticLoadout.Box;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Where an aura's particles are at a moment, as boxes in skin pixels with y up.
 *
 * Also compiled into the 1.8.9 client (client-1.8.9/build.gradle), so only syntax of Java 8 here.
 */
final class AuraShape {

    private AuraShape() {}

    private static boolean is(String style, String name) { return name.equals(style); }

    /** {@code sprite}: two crossed planes for each particle instead of a cube, for a picture on them. */
    static List<Box> boxes(String style, int first, int second, float age, boolean sprite) {
        // Every style moves differently, otherwise each aura is just a recolour
        // of the same ring. Preview space (y up); the feet are at y = -20.
        // The preview's snowfall is dense; a handful of flakes reads as nothing.
        int count = is(style, "snow") ? 60 : is(style, "bloom") ? 22 : is(style, "ring") ? 20 : is(style, "storm") || is(style, "sphere") ? 18 : 14;
        List<Box> boxes = new ArrayList<Box>(count);
        for (int i = 0; i < count; i++) {
            float phase = (float) (i * Math.PI * 2 / count);
            float colorFlip = i % 2 == 0 ? 0 : 1;
            int color = colorFlip == 0 ? first : second;
            switch (style) {
                // A flat circle on the ground, turning slowly.
                case "ring": {
                    float a = age * 0.03f + phase;
                    float r = 12f;
                    boxes.add(new Box(Mth.cos(a) * r, -19.5f, Mth.sin(a) * r, 2.2f, 0.5f, 2.2f, a, color, true));
                    break;
                }
                // Sparks climbing from the feet, restarting at the top.
                case "rising": {
                    float climb = (age * 0.35f + i * 3.1f) % 26f;
                    float a = phase + climb * 0.12f;
                    float r = 7f - climb * 0.12f;
                    boxes.add(new Box(Mth.cos(a) * r, -20f + climb, Mth.sin(a) * r, 1.2f, 1.2f, 1.2f, 0f, color, true));
                    break;
                }
                // The launcher preview's snowfall: flakes all through a 22 wide
                // column, falling slowly while the whole cloud turns.
                case "snow": {
                    float x = scatter(i, 1) * 22f - 11f;
                    float z = scatter(i, 2) * 22f - 11f;
                    float fall = (age * 0.15f + scatter(i, 3) * 26f) % 26f;
                    float turn = age * 0.025f;
                    boxes.add(new Box(x * Mth.cos(turn) + z * Mth.sin(turn), 4f - fall, z * Mth.cos(turn) - x * Mth.sin(turn),
                            1.1f, 1.1f, 1.1f, 0f, color, true));
                    break;
                }
                // Petals turning around the body, tilted and flat.
                case "petals": {
                    float a = age * 0.045f + phase;
                    float r = 10f + Mth.sin(age * 0.05f + i * 2f) * 2f;
                    boxes.add(new Box(Mth.cos(a) * r, -16f + Mth.sin(age * 0.06f + i) * 5f, Mth.sin(a) * r,
                            2.4f, 0.4f, 1.6f, a * 2f, color, true));
                    break;
                }
                // A shell of sparks all around, slowly rolling.
                case "sphere": {
                    float t = phase + age * 0.02f;
                    float y = Mth.cos(t * 1.7f + i) * 9f;
                    float r = Mth.sqrt(Math.max(0.5f, 81f - y * y));
                    float a = t * 2.3f;
                    boxes.add(new Box(Mth.cos(a) * r, -10f + y, Mth.sin(a) * r, 1.1f, 1.1f, 1.1f, 0f, color, true));
                    break;
                }
                // Fast, jittery, two heights: a storm.
                case "storm": {
                    float a = age * 0.11f + phase;
                    float r = 8f + (i % 3) * 2.5f + Mth.sin(age * 0.3f + i) * 1.5f;
                    float y = -18f + (i % 4) * 5f + Mth.sin(age * 0.25f + i * 2f) * 2f;
                    boxes.add(new Box(Mth.cos(a) * r, y, Mth.sin(a) * r, 0.9f, 2.4f, 0.9f, 0f, color, true));
                    break;
                }
                // Bubbles drifting up, wobbling as they go.
                case "bubbles": {
                    float climb = (age * 0.18f + i * 2.4f) % 24f;
                    float a = phase + Mth.sin(age * 0.05f + i) * 0.6f;
                    float r = 8f + Mth.sin(climb * 0.4f + i) * 2f;
                    float size = 0.9f + (i % 3) * 0.5f;
                    boxes.add(new Box(Mth.cos(a) * r, -19f + climb, Mth.sin(a) * r, size, size, size, 0f, color, true));
                    break;
                }
                // Bolts: short flashes that jump between two heights.
                case "bolts": {
                    float a = age * 0.08f + phase;
                    float r = 9f + (i % 2) * 3f;
                    boolean high = Mth.sin(age * 0.45f + i * 3f) > 0.6f;
                    boxes.add(new Box(Mth.cos(a) * r, (high ? -8f : -15f), Mth.sin(a) * r, 0.7f, 3.5f, 0.7f, 0f, color, true));
                    break;
                }
                // Notes floating up, swaying sideways.
                case "notes": {
                    float climb = (age * 0.25f + i * 3.3f) % 22f;
                    float a = phase + Mth.sin(climb * 0.25f) * 0.8f;
                    float r = 7f + Mth.sin(age * 0.04f + i) * 1.5f;
                    boxes.add(new Box(Mth.cos(a) * r, -14f + climb, Mth.sin(a) * r, 1.4f, 1.4f, 0.6f, climb * 0.2f, color, true));
                    break;
                }
                // Petals winding up out of the blossom on the ground (below), wider the higher they get.
                case "bloom": {
                    float climb = (age * 0.2f + scatter(i, 4) * 25f) % 25f;
                    float a = phase * 3f + climb * 0.2f;
                    float r = 4f + climb * 0.3f, size = Math.min(1f, Math.min(climb, 25f - climb) / 4f);
                    boxes.add(new Box(Mth.cos(a) * r, -19f + climb, Mth.sin(a) * r, 1.6f * size, 1.6f * size, 1.6f * size, climb * 0.3f, color, true));
                    break;
                }
                // Leaves spiralling down.
                case "leaves": {
                    float fall = (age * 0.2f + i * 2.9f) % 24f;
                    float a = phase + fall * 0.22f;
                    float r = 9f + Mth.sin(fall * 0.3f) * 2.5f;
                    boxes.add(new Box(Mth.cos(a) * r, 4f - fall, Mth.sin(a) * r, 2f, 0.4f, 1.4f, a, color, true));
                    break;
                }
                // The classic ring around the legs.
                default: {
                    float a = age * 0.05f + phase;
                    float bob = Mth.sin(age * 0.09f + i * 0.9f) * 1.6f;
                    float r = 11f + Mth.sin(age * 0.04f + i) * 1.2f;
                    boxes.add(new Box(Mth.cos(a) * r, -18f + bob + (i % 3) * 2.5f, Mth.sin(a) * r, 1.3f, 1.3f, 1.3f, 0f, color, true));
                    break;
                }
            }
        }
        if (sprite) {
            // A sprite needs a little more room than a plain cube to read.
            float grow = 1.7f;
            List<Box> sprites = new ArrayList<Box>(boxes.size() * 2);
            for (Box b : boxes) {
                // Two flat planes crossed, not a cube: the sprite keeps its own
                // shape from every side, like the preview's flat particles.
                float side = Math.max(b.d(), b.w()) * grow;
                sprites.add(new Box(b.x(), b.y(), b.z(), b.w() * grow, b.h() * grow, 0f, b.rz(), 0xFFFFFFFF, true));
                sprites.add(new Box(b.x(), b.y(), b.z(), 0f, b.h() * grow, side, b.rz(), 0xFFFFFFFF, true));
            }
            boxes = sprites;
        }
        return boxes;
    }

    /** A fixed but patternless number from 0 to 1 for particle {@code i}; even steps would line the flakes up. */
    private static float scatter(int i, int axis) {
        int h = (i * 31 + axis) * 0x9E3779B1;
        h = (h ^ h >>> 15) * 0x85EBCA6B;
        h = (h ^ h >>> 13) * 0xC2B2AE35;
        return ((h ^ h >>> 16) >>> 8) / (float) (1 << 24);
    }
}
