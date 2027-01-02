package dev.blossom.legacy.wear;

/** Centre, size, rotation around z (radians), ARGB colour and whether it glows; skin pixels, y up. As CosmeticLoadout.Box in the big client. */
final class Box {
    private final float x, y, z, w, h, d, rz;
    private final int color;
    private final boolean glow;

    Box(float x, float y, float z, float w, float h, float d, float rz, int color, boolean glow) {
        this.x = x; this.y = y; this.z = z;
        this.w = w; this.h = h; this.d = d;
        this.rz = rz;
        this.color = color;
        this.glow = glow;
    }

    float x() { return x; }
    float y() { return y; }
    float z() { return z; }
    float w() { return w; }
    float h() { return h; }
    float d() { return d; }
    float rz() { return rz; }
    int color() { return color; }
    boolean glow() { return glow; }
}
