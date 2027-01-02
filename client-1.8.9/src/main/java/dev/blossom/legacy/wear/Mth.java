package dev.blossom.legacy.wear;

/** What the shared sources use of the newer game's maths. */
final class Mth {
    private Mth() { }

    static float sin(float v) { return (float) Math.sin(v); }
    static float cos(float v) { return (float) Math.cos(v); }
    static float sqrt(float v) { return (float) Math.sqrt(v); }
    static int floor(float v) { return (int) Math.floor(v); }
    static float clamp(float v, float min, float max) { return Math.max(min, Math.min(max, v)); }
    static float lerp(float t, float from, float to) { return from + (to - from) * t; }
}
